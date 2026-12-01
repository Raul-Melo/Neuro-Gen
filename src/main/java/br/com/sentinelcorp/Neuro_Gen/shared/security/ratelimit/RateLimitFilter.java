package br.com.sentinelcorp.Neuro_Gen.shared.security.ratelimit;

import br.com.sentinelcorp.Neuro_Gen.shared.api.ErrorResponse;
import br.com.sentinelcorp.Neuro_Gen.shared.audit.AuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

/**
 * Aplica limitação de taxa (RNF-SEC.6) em endpoints de autenticação e do Cofre: no máximo N
 * requisições por minuto por IP, com bloqueio progressivo. Excedido o limite, responde 429 com
 * {@code Retry-After} e audita a tentativa como evento de segurança (RNF-OBS.5).
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String AUTH_PREFIX = "/api/v1/auth/";
    private static final String VAULT_PREFIX = "/api/v1/vault/";

    private final RateLimiter limiter;
    private final AuditService audit;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(RateLimiter limiter, AuditService audit, ObjectMapper objectMapper) {
        this.limiter = limiter;
        this.audit = audit;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !(path.startsWith(AUTH_PREFIX) || path.startsWith(VAULT_PREFIX));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String group = request.getRequestURI().startsWith(VAULT_PREFIX) ? "vault" : "auth";
        String ip = clientIp(request);
        String key = group + ":" + ip;

        RateLimiter.Decision decision = limiter.check(key);
        if (decision.allowed()) {
            chain.doFilter(request, response);
            return;
        }

        audit.logSecurity("RATE_LIMIT_EXCEEDED", null, ip, false,
                Map.of("group", group, "path", request.getRequestURI(),
                        "retryAfterSeconds", decision.retryAfterSeconds()));
        writeTooManyRequests(request, response, decision.retryAfterSeconds());
    }

    private void writeTooManyRequests(HttpServletRequest request, HttpServletResponse response,
                                      long retryAfterSeconds) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        ErrorResponse body = ErrorResponse.of(HttpStatus.TOO_MANY_REQUESTS.value(),
                HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(), "RATE_LIMIT_EXCEEDED",
                "Muitas requisições. Tente novamente em " + retryAfterSeconds + "s.",
                request.getRequestURI(), Map.of());
        objectMapper.writeValue(response.getWriter(), body);
    }

    /**
     * IP do cliente. Usa {@link HttpServletRequest#getRemoteAddr()} — <b>não</b> interpreta
     * {@code X-Forwarded-For} manualmente, pois seu valor mais à esquerda é controlado pelo cliente
     * e permitiria burlar o limite rotacionando IPs falsos. Atrás de proxy (Render), o cabeçalho é
     * tratado de forma confiável por {@code server.forward-headers-strategy=framework}, que ajusta o
     * remote address a partir do proxy confiável antes de este filtro executar.
     */
    private static String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
