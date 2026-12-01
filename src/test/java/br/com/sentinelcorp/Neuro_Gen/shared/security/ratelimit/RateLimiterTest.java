package br.com.sentinelcorp.Neuro_Gen.shared.security.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {

    /** Clock mutável para avançar o tempo deterministicamente nos testes. */
    private static final class MutableClock extends Clock {
        private long millis;

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(millis); }
        @Override public long millis() { return millis; }
        void advance(long ms) { this.millis += ms; }
    }

    @Test
    void permiteAteOLimiteEBloqueiaOExcedente() {
        MutableClock clock = new MutableClock();
        RateLimiter limiter = new RateLimiter(5, 60_000, 60_000, 900_000, clock);

        for (int i = 0; i < 5; i++) {
            assertThat(limiter.check("auth:1.1.1.1").allowed())
                    .as("requisição %d dentro do limite", i + 1).isTrue();
        }
        RateLimiter.Decision sixth = limiter.check("auth:1.1.1.1");
        assertThat(sixth.allowed()).isFalse();
        assertThat(sixth.retryAfterSeconds()).isEqualTo(60);
    }

    @Test
    void chavesDiferentesNaoInterferem() {
        MutableClock clock = new MutableClock();
        RateLimiter limiter = new RateLimiter(5, 60_000, 60_000, 900_000, clock);

        for (int i = 0; i < 5; i++) {
            limiter.check("auth:1.1.1.1");
        }
        // Outro IP começa do zero.
        assertThat(limiter.check("auth:2.2.2.2").allowed()).isTrue();
    }

    @Test
    void janelaDeslizanteLiberaAposExpirar() {
        MutableClock clock = new MutableClock();
        RateLimiter limiter = new RateLimiter(5, 60_000, 60_000, 900_000, clock);

        for (int i = 0; i < 5; i++) {
            limiter.check("auth:1.1.1.1");
        }
        assertThat(limiter.check("auth:1.1.1.1").allowed()).isFalse();

        clock.advance(60_000); // janela e bloqueio expiram
        assertThat(limiter.check("auth:1.1.1.1").allowed()).isTrue();
    }

    @Test
    void bloqueioEhProgressivo() {
        MutableClock clock = new MutableClock();
        RateLimiter limiter = new RateLimiter(5, 60_000, 60_000, 900_000, clock);

        for (int i = 0; i < 5; i++) {
            limiter.check("auth:1.1.1.1");
        }
        assertThat(limiter.check("auth:1.1.1.1").retryAfterSeconds()).isEqualTo(60); // 1ª violação

        clock.advance(60_000);
        for (int i = 0; i < 5; i++) {
            limiter.check("auth:1.1.1.1");
        }
        // 2ª violação → bloqueio dobra para 120s.
        assertThat(limiter.check("auth:1.1.1.1").retryAfterSeconds()).isEqualTo(120);
    }
}
