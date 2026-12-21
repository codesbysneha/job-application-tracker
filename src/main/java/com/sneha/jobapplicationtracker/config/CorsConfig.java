package com.sneha.jobapplicationtracker.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class CorsConfig {

    // The frontend addresses that may call this API, separated by commas.
    // Set CORS_ALLOWED_ORIGINS in production (see application-prod.properties).
    @Bean
    public WebMvcConfigurer corsConfigurer(
            @Value("${app.cors.allowed-origins:http://localhost:3000,http://localhost:5173}")
            String[] allowedOrigins) {

        if (Arrays.stream(allowedOrigins)
                .anyMatch(origin -> origin.isBlank() || origin.trim().equals("*"))) {
            throw new IllegalStateException(
                    "app.cors.allowed-origins must list exact frontend addresses, "
                            + "not * and not an empty value."
            );
        }

        return new WebMvcConfigurer() {

            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")

                        // ALLOWED FRONTEND ORIGINS
                        .allowedOrigins(allowedOrigins)

                        // ALLOWED HTTP METHODS
                        .allowedMethods(
                                "GET",
                                "POST",
                                "PUT",
                                "DELETE",
                                "OPTIONS"
                        )

                        // ALLOWED REQUEST HEADERS
                        .allowedHeaders(
                                "Authorization",
                                "Content-Type",
                                "Accept"
                        )

                        // HEADERS EXPOSED TO FRONTEND
                        .exposedHeaders("Location", "Retry-After")

                        // No cookies are used: the token is sent in a header.
                        .allowCredentials(false)

                        // CACHE PREFLIGHT RESPONSE FOR ONE HOUR
                        .maxAge(3600);
            }
        };
    }
}
