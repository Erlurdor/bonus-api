package github.erlurdor.security;

import github.erlurdor.config.security.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("test-secret-key-that-is-long-enough-for-hs256-algorithm!!");
        properties.setExpirationMs(3600000);
        properties.setApiKeys(Map.of("test-key", "READ"));

        jwtTokenProvider = new JwtTokenProvider(properties);
        jwtTokenProvider.init();
    }

    @Test
    @DisplayName("Should generate and validate token for READ role")
    void shouldGenerateAndValidateReadToken() {
        String token = jwtTokenProvider.generateToken(Role.READ);

        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.extractRole(token)).isEqualTo(Role.READ);
    }

    @Test
    @DisplayName("Should generate and validate token for WRITE role")
    void shouldGenerateAndValidateWriteToken() {
        String token = jwtTokenProvider.generateToken(Role.WRITE);

        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.extractRole(token)).isEqualTo(Role.WRITE);
    }

    @Test
    @DisplayName("Should reject invalid token")
    void shouldRejectInvalidToken() {
        assertThat(jwtTokenProvider.validateToken("invalid.token.here")).isFalse();
    }

    @Test
    @DisplayName("Should reject tampered token")
    void shouldRejectTamperedToken() {
        String token = jwtTokenProvider.generateToken(Role.READ);
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";

        assertThat(jwtTokenProvider.validateToken(tampered)).isFalse();
    }
}
