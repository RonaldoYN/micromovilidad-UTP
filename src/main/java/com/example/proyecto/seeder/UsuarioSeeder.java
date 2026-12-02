package com.example.proyecto.seeder;

import com.example.proyecto.enums.Rol;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.service.AuditoriaService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Profile("dev")
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class UsuarioSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    @Value("${app.seeder.password}")
    private String password;

    @Override
    @Transactional
    public void run(String... args) {

        log.info("Ejecutando UsuarioSeeder...");

        // Integrantes del equipo como ADMIN
        crearUsuario(
                "DIGNA IRENE",
                "GUZMAN RIVADENEIRA",
                "U22208250",
                "u22208250@utp.edu.pe",
                "u22208250",
                Rol.ADMIN);

        crearUsuario(
                "KEVIN LEONEL",
                "FLORES LOAYZA",
                "U21309322",
                "u21309322@utp.edu.pe",
                "u21309322",
                Rol.ADMIN);

        crearUsuario(
                "JARED GUILLERMO MAHONRY",
                "TORRES URBINA",
                "U19305896",
                "u19305896@utp.edu.pe",
                "u19305896",
                Rol.ADMIN);

        crearUsuario(
                "RONALDO YASIEL",
                "NUÑEZ VENTURO",
                "U20228992",
                "u20228992@utp.edu.pe",
                "u20228992",
                Rol.ADMIN);

        crearUsuario(
                "JOHN ANDRE",
                "ESPINOZA ORTIZ",
                "U22303581",
                "u22303581@utp.edu.pe",
                "u22303581",
                Rol.ADMIN);

        // Usuarios de prueba: estudiante y seguridad
        crearUsuario(
                "ESTUDIANTE",
                "UTP",
                "U20240001",
                "estudianteutp@utp.edu.pe",
                "estudianteutp",
                Rol.ESTUDIANTE);

        crearUsuario(
                "SEGURIDAD",
                "UTP",
                "SEG202401",
                "seguridadutp@utp.edu.pe",
                "seguridadutp",
                Rol.SEGURIDAD);

        log.info("UsuarioSeeder finalizado.");
    }

    private void crearUsuario(
            String nombres,
            String apellidos,
            String documento,
            String correo,
            String username,
            Rol rol) {

        if (usuarioRepository.existsByUsernameIgnoreCase(username)
                || usuarioRepository.existsByCorreoIgnoreCase(correo)) {

            log.info("Usuario existente: {}", username);
            return;
        }

        Usuario usuario = new Usuario();

        usuario.setNombres(nombres);
        usuario.setApellidos(apellidos);
        usuario.setDocumento(documento);
        usuario.setCorreo(correo);
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRol(rol);
        usuario.setActivo(true);

        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                "SEED",
                "USUARIO",
                guardado.getId(),
                "Usuario inicial creado mediante seeder");

        log.info("Usuario creado: {}", username);
    }
}
