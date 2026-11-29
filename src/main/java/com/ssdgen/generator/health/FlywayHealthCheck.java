package com.ssdgen.generator.health;

import io.quarkus.runtime.StartupEvent;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Liveness;
import org.flywaydb.core.Flyway;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Gives the version of the database schema. The check reads the version one time, at startup. flyway.info() sends
 * queries to the database and logs the H2 version notice of Flyway, so a liveness probe must not call it each time.
 */
@Liveness
@ApplicationScoped
public class FlywayHealthCheck implements HealthCheck {

    @Inject
    Flyway flyway;

    private volatile String schemaVersion;

    void onStart(@Observes StartupEvent event) {
        schemaVersion = flyway.info().current().getVersion().toString();
    }

    @Override
    public HealthCheckResponse call() {
        return HealthCheckResponse.up("db.version." + schemaVersion);
    }
}
