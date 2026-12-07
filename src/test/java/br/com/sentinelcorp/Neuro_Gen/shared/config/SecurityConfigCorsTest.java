package br.com.sentinelcorp.Neuro_Gen.shared.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica que o CORS lê origens separadas por vírgula (CSV) da propriedade
 * {@code neurogen.cors.allowed-origins} — suporte a {@code NEUROGEN_CORS_ALLOWED_ORIGINS} via
 * application-prod.yml (item 2.5).
 */
class SecurityConfigCorsTest {

    @Test
    void deveAceitarOriginsCsvDaPropriedade() throws Exception {
        SecurityConfig config = new SecurityConfig();
        injectAllowedOriginsRaw(config, "https://app.vercel.app,https://outro.vercel.app");

        CorsConfigurationSource source = config.corsConfigurationSource();
        CorsConfiguration cors = source.getCorsConfiguration(mockRequest("/api/users"));

        assertThat(cors).isNotNull();
        assertThat(cors.getAllowedOrigins())
                .containsExactlyInAnyOrder("https://app.vercel.app", "https://outro.vercel.app");
    }

    @Test
    void deveIgnorarEspacosNaListaDeCsv() throws Exception {
        SecurityConfig config = new SecurityConfig();
        injectAllowedOriginsRaw(config, "https://a.com , https://b.com");

        CorsConfigurationSource source = config.corsConfigurationSource();
        CorsConfiguration cors = source.getCorsConfiguration(mockRequest("/api/users"));

        assertThat(cors).isNotNull();
        assertThat(cors.getAllowedOrigins())
                .containsExactlyInAnyOrder("https://a.com", "https://b.com");
    }

    private void injectAllowedOriginsRaw(SecurityConfig config, String value) throws Exception {
        var field = SecurityConfig.class.getDeclaredField("allowedOriginsRaw");
        field.setAccessible(true);
        field.set(config, value);
    }

    private jakarta.servlet.http.HttpServletRequest mockRequest(String path) {
        var req = new org.springframework.mock.web.MockHttpServletRequest("GET", path);
        req.setServerName("example.com");
        return req;
    }
}
