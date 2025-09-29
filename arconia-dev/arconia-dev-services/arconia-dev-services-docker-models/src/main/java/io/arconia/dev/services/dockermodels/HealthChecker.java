package io.arconia.dev.services.dockermodels;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import io.arconia.dev.services.dockermodels.DockerModelsDevServicesProperties.HealthCheck;

/**
 * Utility for performing health checks on model endpoints.
 */
public class HealthChecker {

    private static final Logger logger = LoggerFactory.getLogger(HealthChecker.class);

    private final HttpClient httpClient;
    private final HealthCheck config;

    public HealthChecker(HealthCheck config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(config.getTimeout())
                .build();
    }

    /**
     * Perform a health check on the given endpoint.
     */
    public CompletableFuture<HealthCheckResult> checkHealth(String baseUrl) {
        return checkHealth(baseUrl, config.getPath());
    }

    /**
     * Perform a health check on the given endpoint with custom path.
     */
    public CompletableFuture<HealthCheckResult> checkHealth(String baseUrl, String healthPath) {
        if (!StringUtils.hasText(baseUrl)) {
            return CompletableFuture.completedFuture(
                HealthCheckResult.unhealthy("No base URL provided"));
        }

        String url = buildHealthCheckUrl(baseUrl, healthPath);

        return performHealthCheck(url)
                .exceptionally(throwable -> {
                    logger.debug("Health check failed for {}: {}", url, throwable.getMessage());
                    return HealthCheckResult.unhealthy("Health check request failed: " + throwable.getMessage());
                });
    }

    private CompletableFuture<HealthCheckResult> performHealthCheck(String url) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(config.getTimeout())
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    int statusCode = response.statusCode();
                    boolean isHealthy = statusCode == config.getExpectedStatusCode();

                    if (isHealthy) {
                        logger.debug("Health check successful for {}: HTTP {}", url, statusCode);
                        return HealthCheckResult.healthy();
                    } else {
                        logger.debug("Health check failed for {}: HTTP {}", url, statusCode);
                        return HealthCheckResult.unhealthy("Unexpected status code: " + statusCode);
                    }
                });
    }

    private String buildHealthCheckUrl(String baseUrl, String healthPath) {
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        String normalizedPath = healthPath.startsWith("/") ? healthPath.substring(1) : healthPath;
        return normalizedBaseUrl + normalizedPath;
    }

    /**
     * Perform health checks with retry logic.
     */
    public CompletableFuture<HealthCheckResult> checkHealthWithRetry(String baseUrl) {
        return checkHealthWithRetry(baseUrl, config.getPath());
    }

    /**
     * Perform health checks with retry logic and custom path.
     */
    public CompletableFuture<HealthCheckResult> checkHealthWithRetry(String baseUrl, String healthPath) {
        return checkHealth(baseUrl, healthPath)
                .thenCompose(result -> {
                    if (result.isHealthy()) {
                        return CompletableFuture.completedFuture(result);
                    }

                    if (config.getRetryAttempts() <= 1) {
                        return CompletableFuture.completedFuture(result);
                    }

                    logger.debug("Health check failed, retrying in {}ms", config.getRetryDelay().toMillis());

                    return CompletableFuture.supplyAsync(() -> {
                        try {
                            Thread.sleep(config.getRetryDelay().toMillis());
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return HealthCheckResult.unhealthy("Health check interrupted");
                        }
                        return checkHealth(baseUrl, healthPath).join();
                    });
                });
    }

    /**
     * Result of a health check.
     */
    public static class HealthCheckResult {
        private final boolean healthy;
        private final String message;

        private HealthCheckResult(boolean healthy, String message) {
            this.healthy = healthy;
            this.message = message;
        }

        public static HealthCheckResult healthy() {
            return new HealthCheckResult(true, "Service is healthy");
        }

        public static HealthCheckResult unhealthy(String message) {
            return new HealthCheckResult(false, message);
        }

        public boolean isHealthy() {
            return healthy;
        }

        public String getMessage() {
            return message;
        }

        @Override
        public String toString() {
            return String.format("HealthCheckResult{healthy=%s, message='%s'}", healthy, message);
        }
    }
}