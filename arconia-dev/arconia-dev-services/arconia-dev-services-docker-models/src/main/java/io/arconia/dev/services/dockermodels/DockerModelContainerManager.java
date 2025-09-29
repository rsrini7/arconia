package io.arconia.dev.services.dockermodels;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientConfig;
import com.github.dockerjava.core.DockerClientImpl;
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient;
import com.github.dockerjava.transport.DockerHttpClient;

import io.arconia.dev.services.dockermodels.DockerModelsDevServicesProperties.ContainerConfig;
import io.arconia.dev.services.dockermodels.DockerModelsDevServicesProperties.HealthCheck;

/**
 * Manages connections to Docker containers running ML models.
 */
public class DockerModelContainerManager {

    private static final Logger logger = LoggerFactory.getLogger(DockerModelContainerManager.class);

    private final DockerClient dockerClient;
    private final DockerModelsDevServicesProperties properties;
    private final Map<String, ModelContainer> modelContainers = new HashMap<>();
    private final HealthChecker healthChecker;

    public DockerModelContainerManager(DockerModelsDevServicesProperties properties) {
        this.properties = properties;
        this.dockerClient = createDockerClient();
        this.healthChecker = new HealthChecker(properties.getHealthCheck());
        initializeContainers();
    }

    private DockerClient createDockerClient() {
        DockerClientConfig config = DefaultDockerClientConfig.createDefaultConfigBuilder()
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

    private void initializeContainers() {
        List<ContainerConfig> containerConfigs = properties.getContainers();

        if (containerConfigs.isEmpty()) {
            logger.warn("No container configurations provided. Add container configurations to use Docker Models Dev Services.");
            return;
        }

        for (ContainerConfig config : containerConfigs) {
            try {
                ModelContainer modelContainer = discoverOrCreateContainer(config);
                if (modelContainer != null) {
                    modelContainers.put(config.getName(), modelContainer);
                    logger.info("Initialized container: {} with models: {}",
                        config.getName(), config.getModels().keySet());
                }
            } catch (Exception e) {
                logger.error("Failed to initialize container: {}", config.getName(), e);
            }
        }
    }

    private ModelContainer discoverOrCreateContainer(ContainerConfig config) throws Exception {
        String containerName = config.getName();

        if (containerName == null || containerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Container name cannot be null or empty");
        }

        Container existingContainer = findContainerByName(containerName);

        if (existingContainer != null) {
            logger.debug("Found existing container: {}", containerName);
            return createModelContainerFromExisting(existingContainer, config);
        }

        // For Docker Models, we primarily connect to existing containers
        // Only create new containers if explicitly configured to do so
        if (config.isAutoStart() && config.getImage() != null) {
            logger.info("Container {} not found, creating new container", containerName);
            return createNewContainer(config);
        }

        throw new IllegalStateException("Container not found: " + containerName +
            ". Ensure the container is running or set auto-start=true with a valid image.");
    }

    private Container findContainerByName(String containerName) {
        try {
            List<Container> containers = dockerClient.listContainersCmd()
                    .withShowAll(true)
                    .exec();

            return containers.stream()
                    .filter(container -> container.getNames() != null)
                    .filter(container -> List.of(container.getNames()).contains("/" + containerName))
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            logger.error("Error finding container: {}", containerName, e);
            return null;
        }
    }

    private ModelContainer createModelContainerFromExisting(Container container, ContainerConfig config) throws Exception {
        InspectContainerResponse containerInfo = dockerClient.inspectContainerCmd(container.getId()).exec();

        if (!containerInfo.getState().getRunning()) {
            if (config.isAutoStart()) {
                dockerClient.startContainerCmd(container.getId()).exec();
                logger.info("Started existing container: {}", config.getName());
            } else {
                throw new IllegalStateException("Container is not running: " + config.getName());
            }
        }

        return new ModelContainer(
            container.getId(),
            config.getName(),
            config.getModels(),
            "http://localhost:11434" // Base endpoint - configured endpoints take precedence
        );
    }

    private ModelContainer createNewContainer(ContainerConfig config) throws Exception {
        // For Docker models, we primarily connect to existing containers
        // Creating new containers is not the primary use case
        throw new UnsupportedOperationException("Creating new containers not supported in Docker Models Dev Services. Use existing containers instead.");
    }

    private String extractEndpointFromContainer(InspectContainerResponse containerInfo) {
        // Extract endpoint information from container inspection
        // This method determines the actual endpoint where the model is accessible

        try {
            // For now, return a default endpoint
            // In a full implementation, this would:
            // 1. Inspect container port bindings
            // 2. Determine the actual host port
            // 3. Construct the proper base URL

            logger.debug("Container inspection completed - using configured endpoints");
            return "http://localhost:11434"; // Safe default

        } catch (Exception e) {
            logger.error("Error extracting endpoint from container", e);
            return "http://localhost:11434"; // Safe fallback
        }
    }

    /**
     * Get the endpoint for a specific model.
     */
    public String getModelEndpoint(String modelName) {
        return modelContainers.values().stream()
                .filter(container -> container.getModelEndpoints().containsKey(modelName))
                .findFirst()
                .map(container -> container.getModelEndpoints().get(modelName))
                .orElse(null);
    }

    /**
     * Get all available model endpoints.
     */
    public Map<String, String> getAllModelEndpoints() {
        Map<String, String> allEndpoints = new HashMap<>();
        modelContainers.values().forEach(container ->
            allEndpoints.putAll(container.getModelEndpoints()));
        return allEndpoints;
    }

    /**
     * Check if a container is healthy.
     */
    public boolean isContainerHealthy(String containerName) {
        ModelContainer container = modelContainers.get(containerName);
        if (container == null) {
            return false;
        }

        try {
            InspectContainerResponse containerInfo = dockerClient.inspectContainerCmd(container.getContainerId()).exec();
            return containerInfo.getState().getRunning();
        } catch (Exception e) {
            logger.error("Error checking container health: {}", containerName, e);
            return false;
        }
    }

    /**
     * Perform health check on all containers.
     */
    public CompletableFuture<Map<String, Boolean>> healthCheckAll() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Boolean> healthResults = new HashMap<>();
            modelContainers.forEach((name, container) -> {
                boolean isHealthy = isContainerHealthy(name);
                healthResults.put(name, isHealthy);

                if (isHealthy) {
                    logger.debug("Container {} is healthy", name);
                } else {
                    logger.warn("Container {} is not healthy", name);
                }
            });
            return healthResults;
        });
    }

    /**
     * Get container information.
     */
    public ModelContainer getContainer(String containerName) {
        return modelContainers.get(containerName);
    }

    /**
     * Get all containers.
     */
    public Map<String, ModelContainer> getContainers() {
        return new HashMap<>(modelContainers);
    }

    /**
     * Discover containers dynamically by labels.
     */
    public void discoverContainersByLabels(Map<String, String> labels) {
        try {
            List<Container> containers = dockerClient.listContainersCmd()
                    .withLabelFilter(labels)
                    .exec();

            for (Container container : containers) {
                String containerName = container.getNames()[0].substring(1); // Remove leading slash
                if (!modelContainers.containsKey(containerName)) {
                    logger.info("Discovered new container: {}", containerName);
                    // Create a basic container config for discovered containers
                    // This is a simplified approach - in practice, you might want more sophisticated discovery
                }
            }
        } catch (Exception e) {
            logger.error("Error discovering containers by labels", e);
        }
    }

    /**
     * Close all connections and cleanup resources.
     */
    public void close() {
        try {
            if (dockerClient != null) {
                dockerClient.close();
            }
        } catch (Exception e) {
            logger.error("Error closing Docker client", e);
        }
    }

    /**
     * Container for holding model container information.
     */
    public static class ModelContainer {
        private final String containerId;
        private final String containerName;
        private final Map<String, String> modelEndpoints;

        public ModelContainer(String containerId, String containerName,
                            Map<String, String> modelEndpoints, String baseEndpoint) {
            this.containerId = containerId;
            this.containerName = containerName;
            this.modelEndpoints = new HashMap<>(modelEndpoints);
        }

        public String getContainerId() {
            return containerId;
        }

        public String getContainerName() {
            return containerName;
        }

        public Map<String, String> getModelEndpoints() {
            return modelEndpoints;
        }
    }
}