package io.arconia.dev.services.dockermodels;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySource;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link DockerModelsDevServicesProperties}.
 */
class DockerModelsDevServicesPropertiesTests {

    @Test
    void defaultValues() {
        DockerModelsDevServicesProperties properties = new DockerModelsDevServicesProperties();

        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getDockerHost()).isEqualTo("unix:///var/run/docker.sock");
        assertThat(properties.getShared()).isEqualTo(DockerModelsDevServicesProperties.Shared.NEVER);
        assertThat(properties.getStartupTimeout()).isEqualTo(Duration.ofMinutes(2));
        assertThat(properties.getContainers()).isEmpty();
    }

    @Test
    void customConfiguration() {
        Map<String, String> config = Map.of(
            "arconia.dev.services.docker-models.enabled", "true",
            "arconia.dev.services.docker-models.docker-host", "tcp://localhost:2376",
            "arconia.dev.services.docker-models.shared", "ALWAYS",
            "arconia.dev.services.docker-models.startup-timeout", "5m",
            "arconia.dev.services.docker-models.containers[0].name", "test-container",
            "arconia.dev.services.docker-models.containers[0].image", "test-image:latest",
            "arconia.dev.services.docker-models.containers[0].models[model1]", "http://localhost:8001",
            "arconia.dev.services.docker-models.containers[0].auto-start", "true"
        );

        ConfigurationPropertySource source = new MapConfigurationPropertySource(config);
        Binder binder = new Binder(source);
        DockerModelsDevServicesProperties properties = binder.bind(
            "arconia.dev.services.docker-models",
            DockerModelsDevServicesProperties.class
        ).get();

        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getDockerHost()).isEqualTo("tcp://localhost:2376");
        assertThat(properties.getShared()).isEqualTo(DockerModelsDevServicesProperties.Shared.ALWAYS);
        assertThat(properties.getStartupTimeout()).isEqualTo(Duration.ofMinutes(5));
        assertThat(properties.getContainers()).hasSize(1);

        DockerModelsDevServicesProperties.ContainerConfig containerConfig = properties.getContainers().get(0);
        assertThat(containerConfig.getName()).isEqualTo("test-container");
        assertThat(containerConfig.getImage()).isEqualTo("test-image:latest");
        assertThat(containerConfig.getModels()).containsEntry("model1", "http://localhost:8001");
        assertThat(containerConfig.isAutoStart()).isTrue();
    }

    @Test
    void registryConfiguration() {
        Map<String, String> config = Map.of(
            "arconia.dev.services.docker-models.registry.url", "https://my-registry.com",
            "arconia.dev.services.docker-models.registry.username", "testuser",
            "arconia.dev.services.docker-models.registry.password", "testpass",
            "arconia.dev.services.docker-models.registry.email", "test@example.com"
        );

        ConfigurationPropertySource source = new MapConfigurationPropertySource(config);
        Binder binder = new Binder(source);
        DockerModelsDevServicesProperties properties = binder.bind(
            "arconia.dev.services.docker-models",
            DockerModelsDevServicesProperties.class
        ).get();

        DockerModelsDevServicesProperties.Registry registry = properties.getRegistry();
        assertThat(registry.getUrl()).isEqualTo("https://my-registry.com");
        assertThat(registry.getUsername()).isEqualTo("testuser");
        assertThat(registry.getPassword()).isEqualTo("testpass");
        assertThat(registry.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void healthCheckConfiguration() {
        Map<String, String> config = Map.of(
            "arconia.dev.services.docker-models.health-check.path", "/healthz",
            "arconia.dev.services.docker-models.health-check.timeout", "60s",
            "arconia.dev.services.docker-models.health-check.retry-attempts", "5",
            "arconia.dev.services.docker-models.health-check.retry-delay", "10s",
            "arconia.dev.services.docker-models.health-check.expected-status-code", "201"
        );

        ConfigurationPropertySource source = new MapConfigurationPropertySource(config);
        Binder binder = new Binder(source);
        DockerModelsDevServicesProperties properties = binder.bind(
            "arconia.dev.services.docker-models",
            DockerModelsDevServicesProperties.class
        ).get();

        DockerModelsDevServicesProperties.HealthCheck healthCheck = properties.getHealthCheck();
        assertThat(healthCheck.getPath()).isEqualTo("/healthz");
        assertThat(healthCheck.getTimeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(healthCheck.getRetryAttempts()).isEqualTo(5);
        assertThat(healthCheck.getRetryDelay()).isEqualTo(Duration.ofSeconds(10));
        assertThat(healthCheck.getExpectedStatusCode()).isEqualTo(201);
    }

    @Test
    void connectionConfiguration() {
        Map<String, String> config = Map.of(
            "arconia.dev.services.docker-models.connection.timeout", "2m",
            "arconia.dev.services.docker-models.connection.read-timeout", "90s",
            "arconia.dev.services.docker-models.connection.max-connections", "20",
            "arconia.dev.services.docker-models.connection.pool-timeout", "45s"
        );

        ConfigurationPropertySource source = new MapConfigurationPropertySource(config);
        Binder binder = new Binder(source);
        DockerModelsDevServicesProperties properties = binder.bind(
            "arconia.dev.services.docker-models",
            DockerModelsDevServicesProperties.class
        ).get();

        DockerModelsDevServicesProperties.Connection connection = properties.getConnection();
        assertThat(connection.getTimeout()).isEqualTo(Duration.ofMinutes(2));
        assertThat(connection.getReadTimeout()).isEqualTo(Duration.ofSeconds(90));
        assertThat(connection.getMaxConnections()).isEqualTo(20);
        assertThat(connection.getPoolTimeout()).isEqualTo(Duration.ofSeconds(45));
    }
}