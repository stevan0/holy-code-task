package org.stevan.holycodetask.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@OpenAPIDefinition(info = @Info(
        title = "Release Management API",
        version = "1.0",
        description = "A simple CRUD API for managing software releases."
))
public class OpenApiConfig {
}
