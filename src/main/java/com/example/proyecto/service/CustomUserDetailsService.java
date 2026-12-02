package com.example.proyecto.service;

import com.example.proyecto.repository.UsuarioRepository;

import org.springframework.security.core.userdetails.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.GrantedAuthority;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UsuarioRepository repository;

    public CustomUserDetailsService(
            UsuarioRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        var usuario = repository
                .findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Credenciales incorrectas"));

        if (usuario.getPassword() == null) {
            throw new UsernameNotFoundException(
                    "Credenciales incorrectas");
        }

        List<GrantedAuthority> autoridades = new ArrayList<>();

        autoridades.add(
                new SimpleGrantedAuthority(
                        "ROLE_" + usuario.getRol().name()));

        usuario.getRol().getPermisos().forEach(permiso -> autoridades.add(
                new SimpleGrantedAuthority(permiso.name())));

        return User.withUsername(usuario.getUsername())
                .password(usuario.getPassword())
                .authorities(autoridades)
                .disabled(!Boolean.TRUE.equals(usuario.getActivo()))
                .build();
    }
}
