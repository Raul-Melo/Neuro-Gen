package br.com.sentinelcorp.Neuro_Gen.shared.security.ratelimit;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiter de janela deslizante com bloqueio progressivo (RNF-SEC.6).
 *
 * <p>Por chave (tipicamente IP + grupo de endpoint), permite até {@code maxRequests} requisições
 * dentro de {@code windowMs}. Ao exceder, aplica um bloqueio cuja duração dobra a cada violação
 * consecutiva ({@code baseBlockMs}, {@code 2×}, {@code 4×}, …), até {@code maxBlockMs}.</p>
 *
 * <p>Thread-safe: cada chave é sincronizada individualmente. O {@link Clock} injetável torna o
 * comportamento determinístico em testes.</p>
 */
public class RateLimiter {

    private final int maxRequests;
    private final long windowMs;
    private final long baseBlockMs;
    private final long maxBlockMs;
    private final Clock clock;
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public RateLimiter(int maxRequests, long windowMs, long baseBlockMs, long maxBlockMs, Clock clock) {
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
        this.baseBlockMs = baseBlockMs;
        this.maxBlockMs = maxBlockMs;
        this.clock = clock;
    }

    /** Decisão do limiter: se permitido e, se bloqueado, por quantos segundos aguardar. */
    public record Decision(boolean allowed, long retryAfterSeconds) {
        static Decision allow() {
            return new Decision(true, 0);
        }

        static Decision block(long retryAfterMs) {
            return new Decision(false, Math.max(1, (retryAfterMs + 999) / 1000));
        }
    }

    public Decision check(String key) {
        long now = clock.millis();
        Counter counter = counters.computeIfAbsent(key, k -> new Counter());
        synchronized (counter) {
            if (now < counter.blockedUntil) {
                return Decision.block(counter.blockedUntil - now);
            }
            // Remove marcações fora da janela deslizante.
            while (!counter.hits.isEmpty() && counter.hits.peekFirst() <= now - windowMs) {
                counter.hits.pollFirst();
            }
            if (counter.hits.size() >= maxRequests) {
                counter.violations++;
                long block = Math.min(baseBlockMs * (1L << (counter.violations - 1)), maxBlockMs);
                counter.blockedUntil = now + block;
                return Decision.block(block);
            }
            counter.hits.addLast(now);
            return Decision.allow();
        }
    }

    private static final class Counter {
        private final Deque<Long> hits = new ArrayDeque<>();
        private long blockedUntil = 0L;
        private int violations = 0;
    }
}
