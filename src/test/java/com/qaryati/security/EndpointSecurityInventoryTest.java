/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security;

import com.qaryati.config.PublicEndpoints;
import com.qaryati.security.infra.PermissionRepository;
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

    private static final Pattern AUTHORITY = Pattern.compile("hasAuthority\\('([A-Z_]+)'\\)");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Autowired
    private PermissionRepository permissions;

    @Test
    void everyEndpointIsEitherOnThePublicAllowlistOrProtectedByPreAuthorize() {
        AntPathMatcher matcher = new AntPathMatcher();
        List<String> violations = new ArrayList<>();

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            HandlerMethod handler = entry.getValue();
            if (!handler.getBeanType().getPackageName().startsWith("com.qaryati")) {
                continue;   // framework controllers (springdoc, error page)
            }
            Set<String> paths = entry.getKey().getPathPatternsCondition().getPatternValues();
            Set<RequestMethod> methods = entry.getKey().getMethodsCondition().getMethods();

            boolean publicAuthEndpoint = paths.stream()
                    .allMatch(p -> Arrays.asList(PublicEndpoints.AUTH_POST).contains(p));
            boolean publicRead = methods.equals(Set.of(RequestMethod.GET)) && paths.stream()
                    .allMatch(p -> Arrays.stream(PublicEndpoints.GET).anyMatch(allowed -> matcher.match(allowed, p)));

            if (preAuthorize(handler) == null && !publicAuthEndpoint && !publicRead) {
                violations.add(methods + " " + paths + " -> " + handler.getShortLogMessage());
            }
        }

        assertThat(violations)
                .as("Endpoints that are neither allowlisted in PublicEndpoints nor protected by @PreAuthorize")
                .isEmpty();
    }

    @Test
    void everyAuthorityUsedInPreAuthorizeExistsInTheSeededPermissions() {
        Set<String> used = new TreeSet<>();
        for (HandlerMethod handler : handlerMapping.getHandlerMethods().values()) {
            PreAuthorize annotation = preAuthorize(handler);
            if (annotation != null) {
                Matcher m = AUTHORITY.matcher(annotation.value());
                while (m.find()) {
                    used.add(m.group(1));
                }
            }
        }

        assertThat(used).isNotEmpty();
        assertThat(used).allSatisfy(name ->
                assertThat(permissions.existsByName(name)).as("permission " + name).isTrue());
    }

    private static PreAuthorize preAuthorize(HandlerMethod handler) {
        PreAuthorize onMethod = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), PreAuthorize.class);
        return onMethod != null ? onMethod
                : AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), PreAuthorize.class);
    }
}