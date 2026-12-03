package com.mflogistica.infrastructure.security;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AesGcmPasswordEncoderTest {

    private static final String KEY = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void shouldEncryptAndDecryptPasswordsWithRandomizedAesGcmCiphertext() {
        CryptoService crypto = new CryptoService(KEY);
        AesGcmPasswordEncoder encoder = new AesGcmPasswordEncoder(crypto);

        String first = encoder.encode("password with ñ");
        String second = encoder.encode("password with ñ");

        assertTrue(first.startsWith("aesgcm:v1:"));
        assertNotEquals(first, second);
        assertEquals("password with ñ", crypto.decrypt(first));
        assertTrue(encoder.matches("password with ñ", first));
        assertFalse(encoder.matches("other password", first));
    }

    @Test
    void shouldRejectInvalidKeyLengthAndTamperedCiphertext() {
        assertThrows(IllegalArgumentException.class, () -> new CryptoService(
                Base64.getEncoder().encodeToString("short".getBytes())));

        CryptoService crypto = new CryptoService(KEY);
        String ciphertext = crypto.encrypt("secret");
        String tampered = ciphertext.substring(0, ciphertext.length() - 2) + "AA";

        assertThrows(IllegalArgumentException.class, () -> crypto.decrypt(tampered));
    }

    @Test
    void shouldContinueToAuthenticateLegacyBcryptPasswords() {
        CryptoService crypto = new CryptoService(KEY);
        AesGcmPasswordEncoder encoder = new AesGcmPasswordEncoder(crypto);
        String legacy = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .encode("legacy password");

        assertTrue(encoder.matches("legacy password", legacy));
        assertTrue(encoder.matches("legacy password", "{bcrypt}" + legacy));
        assertFalse(encoder.matches("wrong", legacy));
    }
}
