package com.aryanmouli.common;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class JwtUtilTest {
    private static final String SECRET = "test-secret-at-least-32-characters-long";
    @Test void issuedTokenValidatesWithClaims() {
        String token = JwtUtil.issue(SECRET, "user-1", "a@example.com", 3600);
        JwtUtil.Claims c = JwtUtil.validate(SECRET, token);
        assertThat(c.subject()).isEqualTo("user-1");
        assertThat(c.email()).isEqualTo("a@example.com");
    }
    @Test void tamperedTokenIsRejected() {
        String token = JwtUtil.issue(SECRET, "user-1", "a@example.com", 3600);
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThatThrownBy(() -> JwtUtil.validate(SECRET, tampered))
                .isInstanceOf(ApiException.class).hasMessageContaining("signature");
    }
    @Test void wrongSecretIsRejected() {
        String token = JwtUtil.issue(SECRET, "user-1", "a@example.com", 3600);
        assertThatThrownBy(() -> JwtUtil.validate("another-secret-32-characters-long!", token))
                .isInstanceOf(ApiException.class);
    }
    @Test void expiredTokenIsRejected() {
        String token = JwtUtil.issue(SECRET, "user-1", "a@example.com", -10);
        assertThatThrownBy(() -> JwtUtil.validate(SECRET, token))
                .isInstanceOf(ApiException.class).hasMessageContaining("expired");
    }
    @Test void malformedTokenIsRejected() {
        assertThatThrownBy(() -> JwtUtil.validate(SECRET, "not-a-token"))
                .isInstanceOf(ApiException.class).hasMessageContaining("Malformed");
    }
}
