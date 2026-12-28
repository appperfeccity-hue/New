package com.perfeccity.wallcraft.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** A TPS written to and read from an S3-compatible store (MinIO), including creation of a missing bucket. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
@Import(PostgresContainerConfiguration.class)
class S3StorageIntegrationTest {

    @Container
    static final GenericContainer<?> MINIO = new GenericContainer<>("minio/minio:RELEASE.2025-09-07T16-13-09Z")
            .withCommand("server", "/data")
            .withEnv("MINIO_ROOT_USER", "wallcraft")
            .withEnv("MINIO_ROOT_PASSWORD", "wallcraft-secret")
            .withExposedPorts(9000)
            .waitingFor(Wait.forHttp("/minio/health/live").forPort(9000));

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("wallcraft.storage.type", () -> "s3");
        registry.add("wallcraft.storage.endpoint", () -> "http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000));
        registry.add("wallcraft.storage.region", () -> "us-east-1");
        registry.add("wallcraft.storage.bucket", () -> "wallcraft-it");
        registry.add("wallcraft.storage.access-key", () -> "wallcraft");
        registry.add("wallcraft.storage.secret-key", () -> "wallcraft-secret");
        registry.add("wallcraft.storage.path-style-access", () -> "true");
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    @Test
    void aTpsIsStoredAndReadBack() throws Exception {
        FlowFixtures fx = new FlowFixtures(mvc, json);
        String project = "/api/project/projects/" + fx.preparedProject("consultant", fx.publishedDesign());
        fx.protect(project, "consultant");
        var tps = fx.ok(post(project + "/tps"), "consultant", null);
        byte[] pdf = fx.call(get(project + "/tps/" + tps.get("documentId").asString() + "/content"), "consultant", null)
                .getResponse().getContentAsByteArray();
        assertThat(pdf).startsWith("%PDF".getBytes()).hasSize(tps.get("sizeBytes").asInt());
    }
}
