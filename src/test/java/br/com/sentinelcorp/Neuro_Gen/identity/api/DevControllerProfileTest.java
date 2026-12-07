package br.com.sentinelcorp.Neuro_Gen.identity.api;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica que {@link DevController} declara {@code @Profile("dev")} e portanto não é registrado
 * em perfis de produção — evita vazamento de tokens de verificação em prod (item 2.3).
 */
class DevControllerProfileTest {

    @Test
    void devControllerDeveEstarRestritoAoPerfil_dev() {
        Profile profile = DevController.class.getAnnotation(Profile.class);

        assertThat(profile)
                .as("DevController deve ter @Profile")
                .isNotNull();
        assertThat(profile.value())
                .as("DevController deve ser restrito ao perfil 'dev'")
                .containsExactly("dev");
    }
}
