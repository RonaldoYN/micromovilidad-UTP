package com.example.proyecto.config;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.proyecto.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Expone datos del usuario autenticado y la página actual
 * a todas las vistas (nombre completo, username y rol).
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final UsuarioRepository repository;

    public GlobalModelAdvice(UsuarioRepository repository) {
        this.repository = repository;
    }

    @ModelAttribute("paginaActual")
    public String paginaActual(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("permisos")
    public Set<String> permisos(Authentication auth) {

        if (auth == null) {
            return Set.of();
        }

        return auth.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    @ModelAttribute("usuarioActual")
    public Map<String, String> usuarioActual(Authentication auth) {
        if (auth == null
                || auth instanceof AnonymousAuthenticationToken
                || auth.getName() == null) {
            return Map.of();
        }

        var usuario = repository
                .findByUsernameIgnoreCase(auth.getName())
                .orElse(null);

        if (usuario == null) {
            return Map.of();
        }

        return Map.of(
                "nombre",
                (usuario.getNombres() == null ? "" : usuario.getNombres())
                        + " "
                        + (usuario.getApellidos() == null
                                ? ""
                                : usuario.getApellidos()),
                "username",
                usuario.getUsername(),
                "rol",
                etiqueta(usuario.getRol().name()));
    }

    private String etiqueta(String rol) {
        return switch (rol) {
            case "ADMIN" -> "Administrador";
            case "SEGURIDAD" -> "Seguridad";
            case "COORDINADOR" -> "Coordinador";
            default -> "Estudiante";
        };
    }
}
