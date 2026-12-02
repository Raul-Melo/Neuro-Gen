package br.com.sentinelcorp.Neuro_Gen.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Habilita tarefas agendadas (@Scheduled) — usado pelo motor de disparo de lembretes (EPIC-03).
 * Fornece um {@link Clock} injetável para tornar o agendamento testável (relógio fixo em testes).
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
