package io.arconia.dev.services.dockermodels;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

import io.arconia.dev.services.core.config.DevServicesProperties;

/**
 * Properties for Docker Models Dev Services.
 */
@ConfigurationProperties(prefix = "arconia.dev.services.docker-models")
public class DockerModelsDevServicesProperties implements DevServicesProperties {

    /**
     * Whether the dev service is enabled.
     */
    private boolean enabled = false;

    /**
     * Full name of the container image used in the dev service.
     */
    private String imageName = "custom-model-container:latest";

    /**
     * Docker host to connect to.
     */
    private String dockerHost = "unix:///var/run/docker.sock";

    /**
     * Registry configuration for pulling images.
     */
    @NestedConfigurationProperty
    private Registry registry = new Registry();

    /**
     * Container configurations.
     */
    private List<ContainerConfig> containers = List.of();

    /**
     * Health check configuration.
     */
    @NestedConfigurationProperty
    private HealthCheck healthCheck = new HealthCheck();

    /**
     * Connection configuration.
     */
    @NestedConfigurationProperty
    private Connection connection = new Connection();

    /**
     * When the dev service is shared across applications.
     */
    private Shared shared = Shared.NEVER;

    /**
     * Maximum waiting time for the service to start.
     */
    private Duration startupTimeout = Duration.ofMinutes(2);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, String> getEnvironment() {
        // Return environment variables from the first container if available
        if (containers != null && !containers.isEmpty()) {
            return containers.get(0).getEnvironment();
        }
        return Map.of();
    }

    public String getDockerHost() {
        return dockerHost;
    }

    public void setDockerHost(String dockerHost) {
        this.dockerHost = dockerHost;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
    }

    public Registry getRegistry() {
        return registry;
    }

    public void setRegistry(Registry registry) {
        this.registry = registry;
    }

    public List<ContainerConfig> getContainers() {
        return containers;
    }

    public void setContainers(List<ContainerConfig> containers) {
        this.containers = containers;
        // Update imageName from the first container's image if available
        if (containers != null && !containers.isEmpty()) {
            String firstImage = containers.get(0).getImage();
            if (firstImage != null) {
                this.imageName = firstImage;
            }
        }
    }

    public HealthCheck getHealthCheck() {
        return healthCheck;
    }

    public void setHealthCheck(HealthCheck healthCheck) {
        this.healthCheck = healthCheck;
    }

    public Connection getConnection() {
        return connection;
    }

    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    public Shared getShared() {
        return shared;
    }

    public void setShared(Shared shared) {
        this.shared = shared;
    }

    public Duration getStartupTimeout() {
        return startupTimeout;
    }

    public void setStartupTimeout(Duration startupTimeout) {
        this.startupTimeout = startupTimeout;
    }

    /**
     * Registry configuration.
     */
    public static class Registry {

        /**
         * Registry URL.
         */
        private String url = "https://index.docker.io/v1/";

        /**
         * Username for authentication.
         */
        private String username;

        /**
         * Password for authentication.
         */
        private String password;

        /**
         * Email for authentication.
         */
        private String email;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    /**
     * Container configuration.
     */
    public static class ContainerConfig {

        /**
         * Container name or ID.
         */
        private String name;

        /**
         * Container image name.
         */
        private String image;

        /**
         * Model mappings for this container.
         */
        private Map<String, String> models = new HashMap<>();

        /**
         * Environment variables for the container.
         */
        private Map<String, String> environment = new HashMap<>();

        /**
         * Port mappings.
         */
        private Map<String, String> ports = new HashMap<>();

        /**
         * Labels to identify the container.
         */
        private Map<String, String> labels = new HashMap<>();

        /**
         * Whether to pull the image if not present.
         */
        private boolean pullImage = false;

        /**
         * Whether to start the container if not running.
         */
        private boolean autoStart = false;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getImage() {
            return image;
        }

        public void setImage(String image) {
            this.image = image;
        }

        public Map<String, String> getModels() {
            return models;
        }

        public void setModels(Map<String, String> models) {
            this.models = models;
        }

        public Map<String, String> getEnvironment() {
            return environment;
        }

        public void setEnvironment(Map<String, String> environment) {
            this.environment = environment;
        }

        public Map<String, String> getPorts() {
            return ports;
        }

        public void setPorts(Map<String, String> ports) {
            this.ports = ports;
        }

        public Map<String, String> getLabels() {
            return labels;
        }

        public void setLabels(Map<String, String> labels) {
            this.labels = labels;
        }

        public boolean isPullImage() {
            return pullImage;
        }

        public void setPullImage(boolean pullImage) {
            this.pullImage = pullImage;
        }

        public boolean isAutoStart() {
            return autoStart;
        }

        public void setAutoStart(boolean autoStart) {
            this.autoStart = autoStart;
        }
    }

    /**
     * Health check configuration.
     */
    public static class HealthCheck {

        /**
         * Health check endpoint path.
         */
        private String path = "/health";

        /**
         * Health check timeout.
         */
        private Duration timeout = Duration.ofSeconds(30);

        /**
         * Number of retry attempts.
         */
        private int retryAttempts = 3;

        /**
         * Delay between retry attempts.
         */
        private Duration retryDelay = Duration.ofSeconds(5);

        /**
         * Expected HTTP status code for healthy response.
         */
        private int expectedStatusCode = 200;

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public int getRetryAttempts() {
            return retryAttempts;
        }

        public void setRetryAttempts(int retryAttempts) {
            this.retryAttempts = retryAttempts;
        }

        public Duration getRetryDelay() {
            return retryDelay;
        }

        public void setRetryDelay(Duration retryDelay) {
            this.retryDelay = retryDelay;
        }

        public int getExpectedStatusCode() {
            return expectedStatusCode;
        }

        public void setExpectedStatusCode(int expectedStatusCode) {
            this.expectedStatusCode = expectedStatusCode;
        }
    }

    /**
     * Connection configuration.
     */
    public static class Connection {

        /**
         * Connection timeout.
         */
        private Duration timeout = Duration.ofMinutes(1);

        /**
         * Read timeout.
         */
        private Duration readTimeout = Duration.ofMinutes(1);

        /**
         * Maximum number of connections.
         */
        private int maxConnections = 10;

        /**
         * Connection pool timeout.
         */
        private Duration poolTimeout = Duration.ofSeconds(30);

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public Duration getReadTimeout() {
            return readTimeout;
        }

        public void setReadTimeout(Duration readTimeout) {
            this.readTimeout = readTimeout;
        }

        public int getMaxConnections() {
            return maxConnections;
        }

        public void setMaxConnections(int maxConnections) {
            this.maxConnections = maxConnections;
        }

        public Duration getPoolTimeout() {
            return poolTimeout;
        }

        public void setPoolTimeout(Duration poolTimeout) {
            this.poolTimeout = poolTimeout;
        }
    }
}