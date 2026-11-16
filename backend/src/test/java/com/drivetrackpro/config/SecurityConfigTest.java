package com.drivetrackpro.config;

import com.drivetrackpro.security.JwtAuthFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.DefaultCorsProcessor;

import java.io.IOException;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SecurityConfigTest {

    private CorsConfigurationSource corsSource;

    @BeforeEach
    void setUp() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        String allowedOrigins = Objects.requireNonNull(yaml.getObject())
                .getProperty("app.cors.allowed-origins");
        SecurityConfig securityConfig = new SecurityConfig(mock(JwtAuthFilter.class));
        ReflectionTestUtils.setField(securityConfig, "allowedOrigins",
                new MockEnvironment().resolveRequiredPlaceholders(allowedOrigins));
        corsSource = securityConfig.corsConfigurationSource();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost:5173",
            "http://localhost:3000",
            "https://driving-school-mgmtfrontend.vercel.app"
    })
    void allowsLoginPreflightFromConfiguredOrigins(String origin) throws IOException {
        MockHttpServletRequest request = preflight(origin);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(new DefaultCorsProcessor().processRequest(
                corsSource.getCorsConfiguration(request), request, response));
        assertEquals(200, response.getStatus());
        assertEquals(origin, response.getHeader("Access-Control-Allow-Origin"));
        assertTrue(response.getHeader("Access-Control-Allow-Methods").contains("POST"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").contains("authorization"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").contains("content-type"));
    }

    @Test
    void rejectsLoginPreflightFromUntrustedOrigin() throws IOException {
        MockHttpServletRequest request = preflight("https://untrusted.example");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(new DefaultCorsProcessor().processRequest(
                corsSource.getCorsConfiguration(request), request, response));
        assertEquals(403, response.getStatus());
    }

    private MockHttpServletRequest preflight(String origin) {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/auth/request-otp");
        request.addHeader("Origin", origin);
        request.addHeader("Access-Control-Request-Method", "POST");
        request.addHeader("Access-Control-Request-Headers", "authorization,content-type");
        return request;
    }
}
