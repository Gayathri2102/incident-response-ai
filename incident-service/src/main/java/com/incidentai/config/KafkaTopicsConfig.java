package com.incidentai.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Creates the topics this service publishes to, once, at startup.
 * Names and sizes come from application.yml (incident-service.kafka).
 */
@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic incidentsCreated(IncidentServiceProperties properties) {
        IncidentServiceProperties.Topic topic = properties.kafka().incidentsCreated();
        return TopicBuilder.name(topic.name())
                .partitions(topic.partitions())
                .replicas(topic.replicas())
                .build();
    }
}
