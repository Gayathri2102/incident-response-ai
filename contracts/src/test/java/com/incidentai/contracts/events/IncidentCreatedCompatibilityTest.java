package com.incidentai.contracts.events;

import io.confluent.kafka.schemaregistry.avro.AvroSchema;
import io.confluent.kafka.schemaregistry.client.CachedSchemaRegistryClient;
import io.confluent.kafka.schemaregistry.client.SchemaRegistryClient;
import org.apache.avro.Schema;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks IncidentCreated against a real Schema Registry with BACKWARD compatibility (decision 31).
 * BACKWARD means: a consumer using the NEW schema can still read messages written with the OLD one.
 */
@Testcontainers
class IncidentCreatedCompatibilityTest {

    private static final String SUBJECT = "incidents.created-value";
    private static final Schema ORIGINAL = IncidentCreated.getClassSchema();

    private static final Network NETWORK = Network.newNetwork();

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"))
            .withKraft()
            .withNetwork(NETWORK)
            .withNetworkAliases("kafka");

    @Container
    static final GenericContainer<?> REGISTRY = new GenericContainer<>(DockerImageName.parse("confluentinc/cp-schema-registry:7.6.1"))
            .withNetwork(NETWORK)
            .withExposedPorts(8081)
            .withEnv("SCHEMA_REGISTRY_HOST_NAME", "schema-registry")
            .withEnv("SCHEMA_REGISTRY_LISTENERS", "http://0.0.0.0:8081")
            .withEnv("SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS", "PLAINTEXT://kafka:9092")
            .withEnv("SCHEMA_REGISTRY_KAFKASTORE_TOPIC_REPLICATION_FACTOR", "1")
            .withEnv("SCHEMA_REGISTRY_SCHEMA_COMPATIBILITY_LEVEL", "backward")
            .dependsOn(KAFKA)
            .waitingFor(Wait.forHttp("/subjects").forStatusCode(200));

    private static SchemaRegistryClient client;

    @BeforeAll
    static void registerCurrentSchema() throws Exception {
        String url = "http://" + REGISTRY.getHost() + ":" + REGISTRY.getMappedPort(8081);
        client = new CachedSchemaRegistryClient(url, 10);
        int id = client.register(SUBJECT, new AvroSchema(ORIGINAL));
        assertTrue(id > 0, "registry should accept the current schema");
    }

    @Test
    void sameSchemaIsCompatible() throws Exception {
        assertTrue(client.testCompatibility(SUBJECT, new AvroSchema(ORIGINAL)));
    }

    @Test
    void addingFieldWithDefaultIsAccepted() throws Exception {
        List<Schema.Field> fields = copyOfFields();
        fields.add(new Schema.Field("producer", Schema.create(Schema.Type.STRING), "new optional field", "unknown"));

        assertTrue(client.testCompatibility(SUBJECT, new AvroSchema(recordWith(fields))));
    }

    @Test
    void addingFieldWithoutDefaultIsRejected() throws Exception {
        // Old messages don't have this field and there's no default to fill in, so a new consumer can't read them.
        List<Schema.Field> fields = copyOfFields();
        fields.add(new Schema.Field("producer", Schema.create(Schema.Type.STRING), "new required field"));

        assertFalse(client.testCompatibility(SUBJECT, new AvroSchema(recordWith(fields))));
    }

    @Test
    void changingFieldTypeIsRejected() throws Exception {
        // correlationId was a string; old messages can't be read as an int.
        List<Schema.Field> fields = copyOfFields();
        fields.replaceAll(f -> f.name().equals("correlationId")
                ? new Schema.Field("correlationId", Schema.create(Schema.Type.INT), f.doc())
                : f);

        assertFalse(client.testCompatibility(SUBJECT, new AvroSchema(recordWith(fields))));
    }

    @Test
    void removingFieldIsAcceptedUnderBackward() throws Exception {
        // A new consumer simply ignores the extra field in old messages, so BACKWARD allows this.
        // But an OLD consumer would break if the producer upgraded first: see the open decision on compatibility mode.
        List<Schema.Field> fields = copyOfFields();
        fields.removeIf(f -> f.name().equals("correlationId"));

        assertTrue(client.testCompatibility(SUBJECT, new AvroSchema(recordWith(fields))));
    }

    /** A field can belong to only one schema, so each test works on fresh copies. */
    private static List<Schema.Field> copyOfFields() {
        List<Schema.Field> copies = new ArrayList<>();
        for (Schema.Field f : ORIGINAL.getFields()) {
            copies.add(new Schema.Field(f, f.schema()));
        }
        return copies;
    }

    private static Schema recordWith(List<Schema.Field> fields) {
        Schema schema = Schema.createRecord(ORIGINAL.getName(), ORIGINAL.getDoc(), ORIGINAL.getNamespace(), false);
        schema.setFields(fields);
        return schema;
    }
}
