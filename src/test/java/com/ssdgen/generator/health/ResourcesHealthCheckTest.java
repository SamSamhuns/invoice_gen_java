package com.ssdgen.generator.health;

import org.eclipse.microprofile.health.HealthCheckResponse;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.UncheckedIOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Before the fix, an image without the resource bundle started and reported UP. Then each job failed. */
class ResourcesHealthCheckTest {

    @Test
    void healthIsDownWithoutTheResourceBundle() {
        // HelperCommon.indexCommonFiles throws this exception if the classpath has no directory common/
        HealthCheckResponse response = ResourcesHealthCheck.check(() -> {
            throw new UncheckedIOException(new FileNotFoundException("The classpath has no directory common/."));
        });

        assertEquals("resources", response.getName());
        assertEquals(HealthCheckResponse.Status.DOWN, response.getStatus());
        assertTrue(response.getData().orElseThrow().get("error").toString().contains("common/"));
    }
}
