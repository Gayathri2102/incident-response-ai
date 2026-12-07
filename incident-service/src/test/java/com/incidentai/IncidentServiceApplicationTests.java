package com.incidentai;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.incidentai.config.IncidentServiceProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaAdmin;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the whole app against throwaway Kafka and Postgres containers
 * (no docker compose needed) and checks that it is wired up correctly.
 * Requires Docker to be running.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class IncidentServiceApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"));

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.6.1")).withKraft();

    @Autowired
    TestRestTemplate rest;

    @Autowired
    KafkaAdmin kafkaAdmin;

    @Autowired
    IncidentServiceProperties properties;

    @Test
    void healthIsUpWithDatabaseAndKafka() {
        String body = rest.getForObject("/actuator/health", String.class);

        assertThat(body).contains("\"status\":\"UP\"");
        assertThat(body).contains("\"db\":{\"status\":\"UP\"");
        assertThat(body).contains("\"kafka\":{\"status\":\"UP\"");
    }

    @Test
    void incidentsCreatedTopicExistsAfterStartup() {
        var expected = properties.kafka().incidentsCreated();
        var topics = kafkaAdmin.describeTopics(expected.name());

        assertThat(topics).containsKey(expected.name());
        assertThat(topics.get(expected.name()).partitions()).hasSize(expected.partitions());
    }
}
