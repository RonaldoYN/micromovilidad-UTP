package com.example.proyecto.service;

import com.example.proyecto.dto.VehiculoRequest;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.repository.VehiculoRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehiculoServiceTest {

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private CodigoQrService codigoQrService;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private VehiculoService service;

    private Usuario estudiante;

    @BeforeEach
    void setUp() {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "estudianteutp",
                        "no-aplica",
                        List.of(new SimpleGrantedAuthority("ROLE_ESTUDIANTE"))));

        estudiante = new Usuario();
        estudiante.setId(1L);
        estudiante.setUsername("estudianteutp");
        estudiante.setActivo(true);

        lenient().when(usuarioRepository.findByUsernameIgnoreCase("estudianteutp"))
                .thenReturn(Optional.of(estudiante));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void debeRegistrarVehiculoPropioConCredencialQr() {

        when(codigoQrService.generar("VEH")).thenReturn("VEH-X");

        when(vehiculoRepository.save(any(Vehiculo.class)))
                .thenAnswer(invocacion -> {
                    Vehiculo vehiculo = invocacion.getArgument(0);
                    vehiculo.setId(5L);
                    return vehiculo;
                });

        Vehiculo guardado = service.crear(new VehiculoRequest(
                TipoVehiculo.BICICLETA,
                "abc-123",
                "Trek",
                "FX 2",
                "Rojo"));

        assertNotNull(guardado);
        assertEquals(5L, guardado.getId());
        assertEquals(estudiante, guardado.getPropietario());
        assertEquals("ABC-123", guardado.getSeriePlaca());
        assertEquals("VEH-X", guardado.getCodigoQr());
        assertTrue(guardado.getActivo());

        verify(auditoriaService).registrar(
                eq("CREAR"),
                eq("VEHICULO"),
                eq(5L),
                anyString());
    }

    @Test
    void debeRechazarSerieDuplicada() {

        when(vehiculoRepository.existsBySeriePlacaIgnoreCase("ABC-123"))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.crear(new VehiculoRequest(
                        TipoVehiculo.BICICLETA,
                        "ABC-123",
                        "Trek",
                        "FX 2",
                        "Rojo")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void debeRechazarEdicionDeVehiculoAjeno() {

        Usuario otro = new Usuario();
        otro.setId(2L);
        otro.setUsername("otro");
        otro.setActivo(true);

        Vehiculo ajeno = new Vehiculo();
        ajeno.setId(9L);
        ajeno.setPropietario(otro);
        ajeno.setSeriePlaca("XYZ-999");

        when(vehiculoRepository.findById(9L))
                .thenReturn(Optional.of(ajeno));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.actualizar(9L, new VehiculoRequest(
                        TipoVehiculo.BICICLETA,
                        "XYZ-999",
                        "Trek",
                        "FX 2",
                        "Azul")));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void debeImpedirInhabilitarVehiculoConVisitaActiva() {

        Vehiculo propio = new Vehiculo();
        propio.setId(5L);
        propio.setPropietario(estudiante);
        propio.setSeriePlaca("ABC-123");
        propio.setActivo(true);

        when(vehiculoRepository.findById(5L))
                .thenReturn(Optional.of(propio));

        when(ticketRepository.existsByVehiculoIdAndEstado(
                5L,
                com.example.proyecto.enums.EstadoTicket.ACTIVO))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.cambiarEstado(5L, false));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void vehiculoPreRegistradoPorAlumnoQuedaPendiente() {

        when(codigoQrService.generar("VEH")).thenReturn("VEH-X");
        when(vehiculoRepository.save(any(Vehiculo.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Vehiculo guardado = service.crear(new VehiculoRequest(
                TipoVehiculo.AUTOMOVIL, "AUT-321", "Toyota", "Yaris", "Gris"));

        assertFalse(guardado.estaVerificado());
    }

    @Test
    void seguridadRegistraVehiculoDeOtroAlumnoYaVerificado() {

        comoSeguridad();

        when(codigoQrService.generar("VEH")).thenReturn("VEH-X");
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(estudiante));
        when(vehiculoRepository.save(any(Vehiculo.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Vehiculo guardado = service.crear(1L, new VehiculoRequest(
                TipoVehiculo.BICICLETA, "BIC-777", "Trek", "FX 2", "Azul"));

        assertEquals(estudiante, guardado.getPropietario());
        assertTrue(guardado.estaVerificado());
    }

    @Test
    void alumnoNoPuedeVerificarVehiculos() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.verificar(5L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void seguridadVerificaVehiculoPendiente() {

        comoSeguridad();

        Vehiculo pendiente = new Vehiculo();
        pendiente.setId(5L);
        pendiente.setPropietario(estudiante);
        pendiente.setSeriePlaca("AUT-321");
        pendiente.setVerificado(false);

        when(vehiculoRepository.findById(5L)).thenReturn(Optional.of(pendiente));
        when(vehiculoRepository.save(any(Vehiculo.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        assertTrue(service.verificar(5L).estaVerificado());
        verify(auditoriaService).registrar(eq("VERIFICAR"), eq("VEHICULO"), eq(5L), anyString());
    }

    @Test
    void cambiarPlacaDeVehiculoVerificadoLoDejaPendiente() {

        Vehiculo propio = new Vehiculo();
        propio.setId(5L);
        propio.setPropietario(estudiante);
        propio.setTipo(TipoVehiculo.BICICLETA);
        propio.setSeriePlaca("ABC-123");
        propio.setVerificado(true);

        when(vehiculoRepository.findById(5L)).thenReturn(Optional.of(propio));
        when(vehiculoRepository.save(any(Vehiculo.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Vehiculo guardado = service.actualizar(5L, new VehiculoRequest(
                TipoVehiculo.BICICLETA, "OTRA-999", "Trek", "FX 2", "Rojo"));

        assertFalse(guardado.estaVerificado());
    }

    private void comoSeguridad() {

        Usuario vigilante = new Usuario();
        vigilante.setId(7L);
        vigilante.setUsername("seguridadutp");
        vigilante.setActivo(true);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "seguridadutp",
                        "no-aplica",
                        List.of(
                                new SimpleGrantedAuthority("ROLE_SEGURIDAD"),
                                new SimpleGrantedAuthority("VEHICULO_GESTIONAR"))));

        lenient().when(usuarioRepository.findByUsernameIgnoreCase("seguridadutp"))
                .thenReturn(Optional.of(vigilante));
    }
}
