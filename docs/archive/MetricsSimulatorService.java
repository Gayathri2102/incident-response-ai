package com.incidentai.metrics.service;

import com.incidentai.metrics.model.MetricEvent;
import com.incidentai.metrics.model.MetricEvent.MetricType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Simulates system metrics and publishes to Kafka.
 * Occasionally injects anomaly scenarios to trigger the anomaly detector.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricsSimulatorService {

    private final KafkaTemplate<String, MetricEvent> kafkaTemplate;

    @Value("${kafka.topics.metrics}")
    private String metricsTopic;

    @Value("${simulation.services}")
    private List<String> services;

    private final Random random = new Random();
    private int tickCount = 0;

    @Scheduled(fixedDelayString = "${simulation.interval-ms}")
    public void publishMetrics() {
        tickCount++;
        for (String service : services) {
            publishMetricsForService(service);
        }
        log.debug("Published metrics for {} services (tick #{})", services.size(), tickCount);
    }

    private void publishMetricsForService(String serviceName) {
        String correlationId = UUID.randomUUID().toString();

        // Every 10 ticks, inject an anomaly for one service to test detection
        boolean injectAnomaly = (tickCount % 10 == 0) && serviceName.equals("payment-service");

        publishMetric(serviceName, MetricType.CPU_USAGE,
                injectAnomaly ? 95.0 + random.nextDouble() * 5 : 20.0 + random.nextDouble() * 40,
                "%", correlationId);

        publishMetric(serviceName, MetricType.MEMORY_USAGE,
                injectAnomaly ? 92.0 + random.nextDouble() * 8 : 30.0 + random.nextDouble() * 40,
                "%", correlationId);

        publishMetric(serviceName, MetricType.API_LATENCY_MS,
                injectAnomaly ? 3000.0 + random.nextDouble() * 2000 : 50.0 + random.nextDouble() * 200,
                "ms", correlationId);

        publishMetric(serviceName, MetricType.ERROR_RATE,
                injectAnomaly ? 15.0 + random.nextDouble() * 10 : random.nextDouble() * 2,
                "%", correlationId);
    }

    private void publishMetric(String serviceName, MetricType type,
                                double value, String unit, String correlationId) {
        MetricEvent event = MetricEvent.builder()
                .serviceName(serviceName)
                .metricType(type)
                .value(value)
                .unit(unit)
                .timestamp(Instant.now())
                .correlationId(correlationId)
                .build();

        // Add correlation ID to Kafka message headers for distributed tracing
        var message = MessageBuilder
                .withPayload(event)
                .setHeader(KafkaHeaders.TOPIC, metricsTopic)
                .setHeader(KafkaHeaders.KEY, serviceName)
                .setHeader("correlationId", correlationId)
                .build();

        kafkaTemplate.send(message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish metric for service={} type={}: {}",
                                serviceName, type, ex.getMessage());
                    }
                });
    }
}
