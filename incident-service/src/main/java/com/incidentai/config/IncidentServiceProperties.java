package com.incidentai.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * All incident-service settings, bound from the "incident-service" section of
 * application.yml. Validated at startup: a missing or invalid value stops the
 * app immediately with a clear message, instead of failing later at runtime.
 */
@Validated
@ConfigurationProperties(prefix = "incident-service")
public record IncidentServiceProperties(@Valid @NotNull Kafka kafka) {

    public record Kafka(
            @Valid @NotNull Topic incidentsCreated,
            @NotNull Duration healthTimeout
    ) {}

    public record Topic(
            @NotBlank String name,
            @Min(1) int partitions,
            @Min(1) int replicas
    ) {}
}
