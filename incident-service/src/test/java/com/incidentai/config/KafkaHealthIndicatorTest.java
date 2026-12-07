package com.incidentai.config;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;
import org.springframework.kafka.core.KafkaAdmin;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The failure case: when Kafka can't be reached, the health check must
 * report DOWN within its timeout instead of hanging or throwing.
 */
class KafkaHealthIndicatorTest {

    @Test
    void reportsDownWhenKafkaIsUnreachable() {
        KafkaAdmin unreachable = new KafkaAdmin(
                Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:1"));

        Health health = new KafkaHealthIndicator(unreachable, Duration.ofSeconds(2)).health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("error");
    }
}
