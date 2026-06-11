package org.example.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CorsConfigTest {

    @Test
    void resourceHandlerExposesGeneratedQrCodes() throws Exception {
        ResourceHandlerRegistry registry = new ResourceHandlerRegistry(null, null);

        new CorsConfig().addResourceHandlers(registry);

        Field registrationsField = ResourceHandlerRegistry.class.getDeclaredField("registrations");
        registrationsField.setAccessible(true);
        List<?> registrations = (List<?>) registrationsField.get(registry);

        assertTrue(registrations.toString().contains("/qrcodes/**"));
        assertTrue(registrations.toString().contains("file:data/qrcodes/"));
    }
}
