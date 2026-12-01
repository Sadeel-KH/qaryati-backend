
package com.qaryati.security;

import com.qaryati.config.PublicEndpoints;
import com.qaryati.security.infra.PermissionRepository;
import com.qaryati.security.infra.RoleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class EndpointSecurityInventoryTest {

    private static final Pattern AUTHORITY = Pattern.compile(
            "hasAuthority\\s*\\(\\s*['\"]([A-Z_]+)['\"]\\s*\\)"
    );

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Autowired
    private PermissionRepository permissions;

    @Autowired
    private RoleRepository roles;

    @BeforeEach
    void seedRolesAndPermissions() {
        new SecurityTestDataSeeder(roles, permissions).seed();
    }

    @Test
    void everyEndpointIsEitherPublicOrProtectedByPreAuthorize() {

        AntPathMatcher matcher = new AntPathMatcher();
        List<String> violations = new ArrayList<>();
        int inspected = 0;

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry
                : handlerMapping.getHandlerMethods().entrySet()) {

            HandlerMethod handler = entry.getValue();

            if (!handler.getBeanType().getPackageName()
                    .startsWith("com.qaryati")) {
                continue;
            }

            Set<String> paths = extractPaths(entry.getKey());
            Set<RequestMethod> methods =
                    entry.getKey().getMethodsCondition().getMethods();

            if (paths.isEmpty()) {
                violations.add(
                        "Missing path mapping: "
                        + handler.getShortLogMessage()
                );
                continue;
            }

            if (paths.stream().noneMatch(
                    path -> path.startsWith("/api/v1/"))) {
                continue;
            }

            inspected++;

            boolean publicAuthEndpoint =
                    methods.equals(Set.of(RequestMethod.POST))
                    && paths.stream().allMatch(
                            path -> Arrays.asList(
                                    PublicEndpoints.AUTH_POST
                            ).contains(path)
                    );

            boolean publicRead =
                    methods.equals(Set.of(RequestMethod.GET))
                    && paths.stream().allMatch(
                            path -> Arrays.stream(PublicEndpoints.GET)
                                    .anyMatch(
                                            allowed -> matcher.match(
                                                    allowed, path
                                            )
                                    )
                    );

            if (preAuthorize(handler) == null
                    && !publicAuthEndpoint
                    && !publicRead) {

                violations.add(
                        methods + " " + paths + " -> "
                        + handler.getShortLogMessage()
                );
            }
        }

        assertThat(inspected)
                .as("Number of inspected Qaryati API endpoints")
                .isPositive();

        assertThat(violations)
                .as("Endpoints missing required authorization")
                .isEmpty();
    }

    @Test
    void everyAuthorityUsedInPreAuthorizeExistsInSeededPermissions() {

        Set<String> used = new TreeSet<>();
        List<String> unsupportedExpressions = new ArrayList<>();

        for (HandlerMethod handler
                : handlerMapping.getHandlerMethods().values()) {

            if (!handler.getBeanType().getPackageName()
                    .startsWith("com.qaryati")) {
                continue;
            }

            PreAuthorize annotation = preAuthorize(handler);

            if (annotation == null) {
                continue;
            }

            String expression = annotation.value();
            Matcher matcher = AUTHORITY.matcher(expression);
            boolean matched = false;

            while (matcher.find()) {
                used.add(matcher.group(1));
                matched = true;
            }

            if (expression.contains("hasAuthority") && !matched) {
                unsupportedExpressions.add(
                        expression + " -> "
                        + handler.getShortLogMessage()
                );
            }
        }

        assertThat(unsupportedExpressions)
                .as("Unrecognized hasAuthority expressions")
                .isEmpty();

        assertThat(used)
                .as("Authorities referenced by protected endpoints")
                .isNotEmpty();

        assertThat(used).allSatisfy(name ->
                assertThat(permissions.existsByName(name))
                        .as("Permission in H2: " + name)
                        .isTrue()
        );
    }

    private static Set<String> extractPaths(RequestMappingInfo mapping) {

        if (mapping.getPathPatternsCondition() != null) {
            return mapping.getPathPatternsCondition()
                    .getPatternValues();
        }

        if (mapping.getPatternsCondition() != null) {
            return mapping.getPatternsCondition()
                    .getPatterns();
        }

        return Set.of();
    }

    private static PreAuthorize preAuthorize(HandlerMethod handler) {

        PreAuthorize onMethod =
                AnnotatedElementUtils.findMergedAnnotation(
                        handler.getMethod(),
                        PreAuthorize.class
                );

        return onMethod != null
                ? onMethod
                : AnnotatedElementUtils.findMergedAnnotation(
                        handler.getBeanType(),
                        PreAuthorize.class
                );
    }
}
