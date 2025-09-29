package io.arconia.dev.services.dockermodels;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link DockerModelsDevServicesAutoConfiguration}.
 */
class DockerModelsDevServicesAutoConfigurationTests {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(DockerModelsDevServicesAutoConfiguration.class));

    @Test
    void autoConfigurationNotActivatedWhenDefault() {
        contextRunner
                .run(context -> assertThat(context).doesNotHaveBean(DockerModelContainerManager.class));
    }

    @Test
    void autoConfigurationNotActivatedWhenDisabled() {
        contextRunner
                .withPropertyValues("arconia.dev.services.docker-models.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(DockerModelContainerManager.class));
    }

    @Test
    void containerManagerActivatedWhenEnabled() {
        contextRunner
                .withPropertyValues("arconia.dev.services.docker-models.enabled=true")
                .run(context -> {
                    assertThat(context).hasSingleBean(DockerModelContainerManager.class);
                    assertThat(context).hasSingleBean(HealthChecker.class);
                });
    }

    @Test
    void propertiesBeanIsAvailable() {
        contextRunner
                .withPropertyValues("arconia.dev.services.docker-models.enabled=true")
                .run(context -> {
                    assertThat(context).hasSingleBean(DockerModelsDevServicesProperties.class);
                    DockerModelsDevServicesProperties properties = context.getBean(DockerModelsDevServicesProperties.class);
                    assertThat(properties.isEnabled()).isTrue();
                });
    }
}