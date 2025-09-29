package io.arconia.dev.services.dockermodels;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientImpl;
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient;
import com.github.dockerjava.transport.DockerHttpClient;

import io.arconia.dev.services.dockermodels.DockerModelContainerManager.ModelContainer;

/**
 * Auto-configuration for Docker Models Dev Services.
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "arconia.dev.services.docker-models", name = "enabled", havingValue = "true")
@ConditionalOnClass({DockerClient.class, ModelContainer.class})
@EnableConfigurationProperties(DockerModelsDevServicesProperties.class)
public class DockerModelsDevServicesAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    DockerModelContainerManager dockerModelContainerManager(DockerModelsDevServicesProperties properties) {
        return new DockerModelContainerManager(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    HealthChecker dockerModelHealthChecker(DockerModelsDevServicesProperties properties) {
        return new HealthChecker(properties.getHealthCheck());
    }

    @Bean
    @ConditionalOnMissingBean
    DockerClient dockerClient(DockerModelsDevServicesProperties properties) {
        // Provide a DockerClient bean for users who need direct access
        DefaultDockerClientConfig config = DefaultDockerClientConfig.createDefaultConfigBuilder()
                .withDockerHost(properties.getDockerHost())
                .withRegistryUrl(properties.getRegistry().getUrl())
                .withRegistryUsername(properties.getRegistry().getUsername())
                .withRegistryPassword(properties.getRegistry().getPassword())
                .withRegistryEmail(properties.getRegistry().getEmail())
                .build();

        DockerHttpClient httpClient = new ApacheDockerHttpClient.Builder()
                .dockerHost(config.getDockerHost())
                .sslConfig(config.getSSLConfig())
                .build();

        return DockerClientImpl.getInstance(config, httpClient);
    }
}