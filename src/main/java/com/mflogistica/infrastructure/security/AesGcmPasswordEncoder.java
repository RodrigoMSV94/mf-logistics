package com.mflogistica.infrastructure.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class AesGcmPasswordEncoder implements PasswordEncoder {

    private final CryptoService cryptoService;
    private final BCryptPasswordEncoder legacyEncoder = new BCryptPasswordEncoder();

    public AesGcmPasswordEncoder(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    @Override
    public String encode(CharSequence rawPassword) {
        return cryptoService.encrypt(rawPassword.toString());
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        if (encodedPassword.startsWith("aesgcm:v1:")) {
            return cryptoService.matches(rawPassword.toString(), encodedPassword);
        }
        if (encodedPassword.startsWith("$2a$") || encodedPassword.startsWith("$2b$")
                || encodedPassword.startsWith("$2y$")) {
            return legacyEncoder.matches(rawPassword, encodedPassword);
        }
        if (encodedPassword.startsWith("{bcrypt}")) {
            return legacyEncoder.matches(rawPassword, encodedPassword.substring("{bcrypt}".length()));
        }
        return false;
    }
}
