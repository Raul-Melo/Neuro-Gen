package br.com.sentinelcorp.Neuro_Gen.shared.config;

import br.com.sentinelcorp.Neuro_Gen.shared.audit.AuditService;
import br.com.sentinelcorp.Neuro_Gen.shared.security.ratelimit.RateLimitFilter;
import br.com.sentinelcorp.Neuro_Gen.shared.security.ratelimit.RateLimiter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Registra o {@link RateLimitFilter} antes da cadeia de segurança (RNF-SEC.6), de modo que o limite
 * seja aplicado mesmo a requisições não autenticadas (ex.: brute-force em /login).
 *
 * <p>Parâmetros configuráveis por {@code neurogen.security.rate-limit.*}; padrão: 5 req/min por IP,
 * bloqueio inicial de 60s dobrando a cada violação até 15 min.</p>
 */
@Configuration
public class RateLimitConfig {

    @Bean
    public RateLimiter rateLimiter(
            @Value("${neurogen.security.rate-limit.max-requests:5}") int maxRequests,
            @Value("${neurogen.security.rate-limit.window-seconds:60}") long windowSeconds,
            @Value("${neurogen.security.rate-limit.block-seconds:60}") long blockSeconds,
            @Value("${neurogen.security.rate-limit.max-block-seconds:900}") long maxBlockSeconds,
            Clock clock) {
        return new RateLimiter(maxRequests, windowSeconds * 1000, blockSeconds * 1000,
                maxBlockSeconds * 1000, clock);
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(
            RateLimiter rateLimiter, AuditService audit, ObjectMapper objectMapper) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(
                new RateLimitFilter(rateLimiter, audit, objectMapper));
        registration.addUrlPatterns("/api/v1/auth/*", "/api/v1/vault/*");
        // Antes do filtro de segurança do Spring, para limitar também requisições anônimas.
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER - 10);
        return registration;
    }
}
