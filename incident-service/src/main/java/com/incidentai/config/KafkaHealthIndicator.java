package com.incidentai.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.DescribeClusterOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Reports whether this service can reach Kafka right now.
 * Shows up as "kafka" in /actuator/health.
 *
 * Every call is bounded by a short timeout (incident-service.kafka.health-timeout), so a Kafka outage makes the
 * health check report DOWN quickly instead of hanging.
 */
@Component("kafka")
class KafkaHealthIndicator implements HealthIndicator {

    private final KafkaAdmin kafkaAdmin;
    private final int timeoutMs;

    @Autowired
    KafkaHealthIndicator(KafkaAdmin kafkaAdmin, IncidentServiceProperties properties) {
        this(kafkaAdmin, properties.kafka().healthTimeout());
    }

    KafkaHealthIndicator(KafkaAdmin kafkaAdmin, Duration timeout) {
        this.kafkaAdmin = kafkaAdmin;
        this.timeoutMs = (int) timeout.toMillis();
    }

    @Override
    public Health health() {
        Map<String, Object> props = new HashMap<>(kafkaAdmin.getConfigurationProperties());
        props.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, timeoutMs);
        props.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, timeoutMs);

        AdminClient client = AdminClient.create(props);
        try {
            String clusterId = client
                    .describeCluster(new DescribeClusterOptions().timeoutMs(timeoutMs))
                    .clusterId()
                    .get(timeoutMs + 1000, TimeUnit.MILLISECONDS);
            return Health.up().withDetail("clusterId", clusterId).build();
        } catch (Exception e) {
            return Health.down().withDetail("error", e.getClass().getSimpleName()).build();
        } finally {
            client.close(Duration.ofSeconds(1));
        }
    }
}
