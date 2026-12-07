package br.com.sentinelcorp.Neuro_Gen.shared.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Verifica o comportamento fail-fast do {@link AuthorizationServerConfig} em relação ao par RSA.
 * Em perfil "prod" sem as chaves, a aplicação deve recusar a inicialização (ADR-007 / 2.2).
 */
class AuthorizationServerConfigTest {

    @Test
    void prodSemChavesRsaDeveLancarExcecao() {
        NeuroGenProperties props = new NeuroGenProperties();
        props.setJwtPrivateKey(null);
        props.setJwtPublicKey(null);

        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");

        AuthorizationServerConfig config = new AuthorizationServerConfig(props, env);

        assertThatThrownBy(config::jwkSource)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_PRIVATE_KEY");
    }

    @Test
    void devSemChavesRsaDeveGerarParEfemero() {
        NeuroGenProperties props = new NeuroGenProperties();
        props.setJwtPrivateKey("");
        props.setJwtPublicKey("");

        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");

        AuthorizationServerConfig config = new AuthorizationServerConfig(props, env);

        assertThatCode(config::jwkSource).doesNotThrowAnyException();
    }

    @Test
    void testSemChavesRsaDeveGerarParEfemero() {
        NeuroGenProperties props = new NeuroGenProperties();
        props.setJwtPrivateKey(null);

        MockEnvironment env = new MockEnvironment();
        // sem perfil ativo — comportamento padrão (dev/test)

        AuthorizationServerConfig config = new AuthorizationServerConfig(props, env);

        assertThatCode(config::jwkSource).doesNotThrowAnyException();
    }
}
