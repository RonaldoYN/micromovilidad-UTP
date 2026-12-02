package com.example.proyecto.security;

import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEncoderTest {

    @Test
    void debeCifrarYValidarPassword() {

        var encoder = new BCryptPasswordEncoder(12);

        String password = "PasswordTest2026!";

        String hash = encoder.encode(password);

        assertNotEquals(password, hash);

        assertTrue(
                encoder.matches(password, hash));

        assertFalse(
                encoder.matches("incorrecta", hash));
    }
}
