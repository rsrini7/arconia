package io.arconia.dev.services.dockermodels;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;


import io.arconia.dev.services.dockermodels.DockerModelsDevServicesProperties.ContainerConfig;
import io.arconia.dev.services.dockermodels.DockerModelsDevServicesProperties.HealthCheck;

/**
 * Manages connections to AI model servers, including Docker Desktop GenAI Stack models.
 * Supports both containerized models and external model servers via HTTP APIs.
 */
public class DockerModelContainerManager {

    private static final Logger logger = LoggerFactory.getLogger(DockerModelContainerManager.class);

    private final DockerModelsDevServicesProperties properties;
    private final Map<String, ModelContainer> modelContainers = new HashMap<>();
    private final HealthChecker healthChecker;

    public DockerModelContainerManager(DockerModelsDevServicesProperties properties) {
        this.properties = properties;
        this.healthChecker = new HealthChecker(properties.getHealthCheck());
        initializeModelEndpoints();
    }


    private void initializeModelEndpoints() {
        List<ContainerConfig> containerConfigs = properties.getContainers();

        if (containerConfigs.isEmpty()) {
            logger.warn("No model configurations provided. Add model configurations to use Docker Models Dev Services.");
            return;
        }

        for (ContainerConfig config : containerConfigs) {
            try {
                ModelContainer modelContainer = createModelContainerFromConfig(config);
                if (modelContainer != null) {
                    modelContainers.put(config.getName(), modelContainer);
                    logger.info("Initialized model server: {} with endpoints: {}",
                        config.getName(), config.getModels().keySet());
                }
            } catch (Exception e) {
                logger.error("Failed to initialize model server: {}", config.getName(), e);
            }
        }
    }

    private ModelContainer createModelContainerFromConfig(ContainerConfig config) throws Exception {
        String serverName = config.getName();

        if (serverName == null || serverName.trim().isEmpty()) {
            throw new IllegalArgumentException("Server name cannot be null or empty");
        }

        if (config.getModels().isEmpty()) {
            throw new IllegalArgumentException("No model endpoints configured for server: " + serverName);
        }

        logger.debug("Initialized model server: {} with {} models", serverName, config.getModels().size());

        return new ModelContainer(
            "http-" + serverName, // Use HTTP identifier instead of container ID
            serverName,
            config.getModels(),
            "http://localhost:11434" // Base endpoint
        );
    }

    /**
     * Check if a model server is accessible by making a health check request.
     */
    private boolean isModelServerAccessible(String baseUrl) {
        try {
            HealthChecker.HealthCheckResult result = healthChecker.checkHealth(baseUrl).get();
            return result.isHealthy();
        } catch (Exception e) {
            logger.debug("Model server not accessible at {}: {}", baseUrl, e.getMessage());
            return false;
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
     * Check if a model server is healthy by testing its endpoints.
     */
    public boolean isModelServerHealthy(String serverName) {
        ModelContainer container = modelContainers.get(serverName);
        if (container == null) {
            return false;
        }

        // Test a few endpoints to see if the server is responsive
        return container.getModelEndpoints().values().stream()
                .anyMatch(this::isModelServerAccessible);
    }

    /**
     * Perform health check on all model servers.
     */
    public CompletableFuture<Map<String, Boolean>> healthCheckAll() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Boolean> healthResults = new HashMap<>();
            modelContainers.forEach((name, container) -> {
                boolean isHealthy = isModelServerHealthy(name);
                healthResults.put(name, isHealthy);

                if (isHealthy) {
                    logger.debug("Model server {} is healthy", name);
                } else {
                    logger.warn("Model server {} is not accessible", name);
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
     * Discover model servers dynamically by testing common endpoints.
     */
    public void discoverModelServers() {
        // Test common model server endpoints
        String[] commonEndpoints = {
            "http://localhost:11434",
            "http://localhost:12434",
            "http://localhost:8001",
            "http://localhost:8080"
        };

        for (String endpoint : commonEndpoints) {
            try {
                if (isModelServerAccessible(endpoint)) {
                    logger.info("Discovered model server at: {}", endpoint);
                    // Could create a default model container here
                }
            } catch (Exception e) {
                logger.debug("No model server found at: {}", endpoint);
            }
        }
    }

    /**
     * Close all connections and cleanup resources.
     */
    public void close() {
        // Clean up any HTTP connections or resources if needed
        logger.debug("Closing Docker Model Container Manager");
        modelContainers.clear();
    }

    /**
     * Container for holding model server information.
     */
    public static class ModelContainer {
        private final String serverId;
        private final String serverName;
        private final Map<String, String> modelEndpoints;

        public ModelContainer(String serverId, String serverName,
                            Map<String, String> modelEndpoints, String baseEndpoint) {
            this.serverId = serverId;
            this.serverName = serverName;
            this.modelEndpoints = new HashMap<>(modelEndpoints);
        }

        public String getServerId() {
            return serverId;
        }

        public String getServerName() {
            return serverName;
        }

        public Map<String, String> getModelEndpoints() {
            return modelEndpoints;
        }
    }
}