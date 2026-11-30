package com.ssdgen.generator.health;

import com.ssdgen.generator.documents.data.helper.HelperCommon;
import io.quarkus.runtime.StartupEvent;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.io.UncheckedIOException;
import java.util.function.IntSupplier;
import java.util.logging.Logger;

/**
 * Reports DOWN if the resource bundle common/ is missing (PKG-2). Without the bundle, the app starts, but each document
 * fails. The check makes the index of common/ (HelperCommon) one time, at startup. The bundle is on the classpath, thus
 * it does not change while the app runs.
 */
@Readiness
@ApplicationScoped
public class ResourcesHealthCheck implements HealthCheck {

    private static final Logger LOGGER = Logger.getLogger(ResourcesHealthCheck.class.getName());

    private volatile HealthCheckResponse response;

    void onStart(@Observes StartupEvent event) {
        response = check(HelperCommon::indexCommonFiles);
    }

    @Override
    public HealthCheckResponse call() {
        return response;
    }

    /** Makes the index with {@code index}. If the index fails, logs the cause as an error and reports DOWN. */
    static HealthCheckResponse check(IntSupplier index) {
        try {
            return HealthCheckResponse.named("resources").up().withData("files", index.getAsInt()).build();
        } catch (UncheckedIOException e) {
            String cause = e.getCause().getMessage();
            LOGGER.severe("The resource bundle is not available. Each job fails, and the health check reports DOWN. "
                    + "Cause: " + cause);
            return HealthCheckResponse.named("resources").down().withData("error", cause).build();
        }
    }
}
