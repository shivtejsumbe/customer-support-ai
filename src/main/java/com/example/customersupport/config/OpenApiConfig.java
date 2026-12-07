package com.example.customersupport.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
    title = "Customer Support AI API",
    version = "1.0.0",
    description = "REST API for customer support chat, PDF ingestion, and health checks."
))
public class OpenApiConfig {}
