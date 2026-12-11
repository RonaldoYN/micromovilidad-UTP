package com.example.proyecto.service;

import com.example.proyecto.dto.UsuarioRequest;
import com.example.proyecto.enums.Rol;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private UsuarioService service;

    @Test
    void debeRegistrarUsuario() {

        UsuarioRequest request = new UsuarioRequest(
                "Juan",
                "Perez",
                "juan@gmail.com",
                "u20249999",
                "juan",
                "PasswordTest2026!");

        when(encoder.encode(anyString()))
                .thenReturn("hash-de-prueba");

        when(repository.save(any(Usuario.class)))
                .thenAnswer(invocation -> {
                    Usuario usuario = invocation.getArgument(0);
                    usuario.setId(1L);
                    return usuario;
                });

        Usuario resultado = service.registrarUsuario(request);

        assertEquals("juan", resultado.getUsername());
        assertEquals("U20249999", resultado.getDocumento());
        assertEquals(Rol.ESTUDIANTE, resultado.getRol());
        assertTrue(resultado.getActivo());

        assertEquals(
                "hash-de-prueba",
                resultado.getPassword());

        verify(repository).save(any(Usuario.class));

        verify(auditoriaService).registrar(
                eq("CREAR"),
                eq("USUARIO"),
                eq(1L),
                anyString());
    }

    @Test
    void debeRechazarCorreoDuplicado() {

        UsuarioRequest request = new UsuarioRequest(
                "Juan",
                "Perez",
                "juan@gmail.com",
                "U20249999",
                "juan",
                "PasswordTest2026!");

        when(repository.existsByCorreoIgnoreCase(
                "juan@gmail.com")).thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> service.registrarUsuario(request));

        verify(repository, never())
                .save(any(Usuario.class));
    }

    @Test
    void debeRechazarDocumentoDuplicado() {

        UsuarioRequest request = new UsuarioRequest(
                "Juan",
                "Perez",
                "juan@gmail.com",
                "U20240001",
                "juan",
                "PasswordTest2026!");

        when(repository.existsByDocumentoIgnoreCase(
                "U20240001")).thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> service.registrarUsuario(request));

        verify(repository, never())
                .save(any(Usuario.class));
    }

    @Test
    void debeRechazarUsuarioInexistente() {

        assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerUsuario(999L));
    }
}
