package com.qaryati.config;

import com.qaryati.common.error.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class OpenApiConfig {

    private static final String ERROR_REF = "#/components/schemas/ErrorResponse";

    @Bean
    public OpenAPI qaryatiOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Qaryati API")
                        .version("v1")
                        .description("Palestinian villages knowledge platform. "
                                + "Authenticate with POST /api/v1/auth/login, then send "
                                + "the token as 'Authorization: Bearer <token>'. "
                                + "All errors use the ErrorResponse format."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    /** Adds the ErrorResponse schema, standard error responses and a summary to every operation. */
    @Bean
    public OpenApiCustomizer errorsAndSummaries() {
        return openApi -> {
            Map<String, Schema> errorSchemas = ModelConverters.getInstance()
                    .readAll(ErrorResponse.class);
            errorSchemas.forEach((name, schema) -> openApi.getComponents().addSchemas(name, schema));

            openApi.getPaths().forEach((path, item) ->
                    item.readOperationsMap().forEach((method, op) -> {
                        if (op.getSummary() == null || op.getSummary().isBlank()) {
                            op.setSummary(summaryFor(method.name(), path));
                        }
                        boolean isAuthPublic = path.startsWith("/api/v1/auth/register")
                                || path.startsWith("/api/v1/auth/login");
                        boolean hasBody = op.getRequestBody() != null;
                        boolean hasPathId = path.contains("{");
                        boolean isWrite = !method.name().equals("GET");

                        if (hasBody || op.getParameters() != null) {
                            add(op, "400", "Validation failed or malformed request");
                        }
                        if (!isAuthPublic && isWrite) {
                            add(op, "401", "Missing, invalid or expired token");
                            add(op, "403", "Role not allowed");
                        }
                        if (path.endsWith("/auth/login")) {
                            add(op, "401", "Invalid credentials");
                        }
                        if (hasPathId) {
                            add(op, "404", "Record not found");
                        }
                        if (isWrite && !path.endsWith("/auth/login")) {
                            add(op, "409", "Version conflict or data integrity violation");
                        }
                        add(op, "429", "Rate limit exceeded");
                        add(op, "500", "Unexpected error");
                    }));
        };
    }

    private static void add(Operation op, String code, String description) {
        if (op.getResponses().containsKey(code)) {
            return;
        }
        op.getResponses().addApiResponse(code, new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref(ERROR_REF)))));
    }

    private static String summaryFor(String method, String path) {
        String resource = path.replace("/api/v1/", "").replaceAll("[{}]", "");
        String verb = switch (method) {
            case "GET" -> path.endsWith("}") ? "Get" : "List";
            case "POST" -> "Create";
            case "PUT" -> "Update";
            case "PATCH" -> "Patch";
            case "DELETE" -> "Delete";
            default -> method;
        };
        return verb + " " + resource;
    }
}