package com.example.proyecto.security;

import com.example.proyecto.service.AuditoriaService;

import org.springframework.stereotype.Component;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;

@Component
public class AuthenticationListener {

    private final AuditoriaService auditoriaService;

    public AuthenticationListener(
            AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @EventListener
    public void loginExitoso(AuthenticationSuccessEvent evento) {

        auditoriaService.registrar(
                evento.getAuthentication().getName(),
                "LOGIN",
                "SESION",
                null,
                "Inicio de sesión exitoso");
    }
}
