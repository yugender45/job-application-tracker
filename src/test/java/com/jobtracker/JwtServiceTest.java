package com.jobtracker;

import com.jobtracker.config.JwtService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-that-is-at-least-32-bytes-long";

    @Test
    void generatedTokenIsValidAndCarriesUsername() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken("asha");

        assertTrue(service.isValid(token));
        assertEquals("asha", service.extractUsername(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken("asha");

        assertFalse(service.isValid(token + "x"));
        assertFalse(service.isValid("not-a-jwt"));
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = new JwtService("another-secret-that-is-also-32-bytes-long!!", 60_000).generateToken("asha");

        assertFalse(new JwtService(SECRET, 60_000).isValid(token));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService service = new JwtService(SECRET, -1_000);

        assertFalse(service.isValid(service.generateToken("asha")));
    }
}
