package com.example.proyecto.service;

import com.example.proyecto.dto.IncidenciaRequest;
import com.example.proyecto.dto.IngresoRequest;
import com.example.proyecto.dto.SalidaRequest;
import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.enums.TipoMovimiento;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Campus;
import com.example.proyecto.model.Espacio;
import com.example.proyecto.model.Movimiento;
import com.example.proyecto.model.Ticket;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.model.Zona;
import com.example.proyecto.repository.EspacioRepository;
import com.example.proyecto.repository.MovimientoRepository;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.repository.VehiculoRepository;
import com.example.proyecto.repository.ZonaRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstacionamientoServiceTest {

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private ZonaRepository zonaRepository;

    @Mock
    private EspacioRepository espacioRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private MovimientoRepository movimientoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CodigoQrService codigoQrService;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private EstacionamientoService service;

    private Usuario propietario;
    private Vehiculo vehiculo;
    private Zona zona;
    private Espacio espacio;

    @BeforeEach
    void setUp() {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "seguridadutp",
                        "no-aplica",
                        List.of(new SimpleGrantedAuthority("ROLE_SEGURIDAD"))));

        propietario = new Usuario();
        propietario.setId(1L);
        propietario.setUsername("estudianteutp");
        propietario.setActivo(true);

        Campus campus = new Campus();
        campus.setId(1L);
        campus.setNombre("Lima Centro");
        campus.setActivo(true);

        zona = new Zona();
        zona.setId(2L);
        zona.setCampus(campus);
        zona.setNombre("Zona Bicicletas");
        zona.setTipoVehiculo(TipoVehiculo.BICICLETA);
        zona.setActivo(true);

        espacio = new Espacio();
        espacio.setId(3L);
        espacio.setZona(zona);
        espacio.setCodigo("LC-BIC-01");
        espacio.setEstado(EstadoEspacio.LIBRE);

        vehiculo = new Vehiculo();
        vehiculo.setId(4L);
        vehiculo.setPropietario(propietario);
        vehiculo.setTipo(TipoVehiculo.BICICLETA);
        vehiculo.setSeriePlaca("ABC-123");
        vehiculo.setActivo(true);
        vehiculo.setCodigoQr("VEH-X");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void debeRegistrarIngresoYMarcarEspacioOcupado() {

        when(vehiculoRepository.buscarPorIdConBloqueo(4L))
                .thenReturn(Optional.of(vehiculo));

        when(zonaRepository.findById(2L))
                .thenReturn(Optional.of(zona));

        when(espacioRepository.buscarPorEstadoConBloqueo(
                eq(2L),
                eq(EstadoEspacio.LIBRE),
                any()))
                .thenReturn(List.of(espacio));

        when(ticketRepository.existsByEspacioIdAndEstado(
                3L,
                EstadoTicket.ACTIVO))
                .thenReturn(false);

        when(codigoQrService.generar("TCK"))
                .thenReturn("TCK-X");

        when(ticketRepository.save(any(Ticket.class)))
                .thenAnswer(invocacion -> {
                    Ticket ticket = invocacion.getArgument(0);
                    ticket.setId(10L);
                    return ticket;
                });

        when(usuarioRepository.findByUsernameIgnoreCase("seguridadutp"))
                .thenReturn(Optional.of(operador()));

        when(movimientoRepository.save(any(Movimiento.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Ticket resultado = service.registrarIngreso(
                new IngresoRequest(4L, 2L));

        assertNotNull(resultado);
        assertEquals(EstadoTicket.ACTIVO, resultado.getEstado());
        assertEquals(vehiculo, resultado.getVehiculo());
        assertEquals(espacio, resultado.getEspacio());
        assertEquals("TCK-X", resultado.getCodigoQr());
        assertEquals(EstadoEspacio.OCUPADO, espacio.getEstado());

        verify(espacioRepository).save(espacio);

        ArgumentCaptor<Movimiento> captor =
                ArgumentCaptor.forClass(Movimiento.class);

        verify(movimientoRepository).save(captor.capture());
        assertEquals(TipoMovimiento.INGRESO, captor.getValue().getTipo());

        verify(auditoriaService).registrar(
                eq("INGRESO"),
                eq("TICKET"),
                eq(10L),
                anyString());
    }

    @Test
    void debeRechazarIngresoSiElVehiculoYaTieneVisitaActiva() {

        when(vehiculoRepository.buscarPorIdConBloqueo(4L))
                .thenReturn(Optional.of(vehiculo));

        when(ticketRepository.existsByVehiculoIdAndEstado(
                4L,
                EstadoTicket.ACTIVO))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarIngreso(new IngresoRequest(4L, 2L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(ticketRepository, never()).save(any());
        verify(espacioRepository, never()).save(any());
    }

    @Test
    void debeRechazarIngresoDeVehiculoPendienteDeVerificacion() {

        vehiculo.setVerificado(false);

        when(vehiculoRepository.buscarPorIdConBloqueo(4L))
                .thenReturn(Optional.of(vehiculo));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarIngreso(new IngresoRequest(4L, 2L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(ticketRepository, never()).save(any());
        verify(espacioRepository, never()).save(any());
    }

    @Test
    void debeRechazarIngresoSiNoHayEspaciosLibres() {

        when(vehiculoRepository.buscarPorIdConBloqueo(4L))
                .thenReturn(Optional.of(vehiculo));

        when(zonaRepository.findById(2L))
                .thenReturn(Optional.of(zona));

        when(espacioRepository.buscarPorEstadoConBloqueo(
                eq(2L),
                eq(EstadoEspacio.LIBRE),
                any()))
                .thenReturn(List.of());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarIngreso(new IngresoRequest(4L, 2L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void debeRechazarIngresoEnZonaDeOtroTipo() {

        zona.setTipoVehiculo(TipoVehiculo.SCOOTER);

        when(vehiculoRepository.buscarPorIdConBloqueo(4L))
                .thenReturn(Optional.of(vehiculo));

        when(zonaRepository.findById(2L))
                .thenReturn(Optional.of(zona));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarIngreso(new IngresoRequest(4L, 2L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(espacioRepository, never()).save(any());
    }

    @Test
    void debeRegistrarSalidaYCerrarTicket() {

        Ticket ticket = ticketActivo();
        espacio.setEstado(EstadoEspacio.OCUPADO);

        when(ticketRepository.buscarPorCodigoQrConBloqueo("TCK-X"))
                .thenReturn(Optional.of(ticket));

        when(espacioRepository.buscarPorIdConBloqueo(3L))
                .thenReturn(Optional.of(espacio));

        when(ticketRepository.save(any(Ticket.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        when(usuarioRepository.findByUsernameIgnoreCase("seguridadutp"))
                .thenReturn(Optional.of(operador()));

        when(movimientoRepository.save(any(Movimiento.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Ticket resultado = service.registrarSalida(
                new SalidaRequest("TCK-X"));

        assertEquals(EstadoTicket.CERRADO, resultado.getEstado());
        assertNotNull(resultado.getFechaHoraSalida());
        assertEquals(EstadoEspacio.LIBRE, espacio.getEstado());

        verify(espacioRepository).save(espacio);
        verify(movimientoRepository).save(argThat(
                movimiento -> movimiento.getTipo() == TipoMovimiento.SALIDA));

        verify(auditoriaService).registrar(
                eq("SALIDA"),
                eq("TICKET"),
                eq(10L),
                anyString());
    }

    @Test
    void debeRechazarSalidaDeTicketCerrado() {

        Ticket ticket = ticketActivo();
        ticket.setEstado(EstadoTicket.CERRADO);
        ticket.setFechaHoraSalida(Instant.now());

        when(ticketRepository.buscarPorCodigoQrConBloqueo("TCK-X"))
                .thenReturn(Optional.of(ticket));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarSalida(new SalidaRequest("TCK-X")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(espacioRepository, never()).save(any());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void debeRegistrarIncidenciaSinCerrarTicket() {

        Ticket ticket = ticketActivo();

        when(ticketRepository.buscarPorIdConBloqueo(10L))
                .thenReturn(Optional.of(ticket));

        when(usuarioRepository.findByUsernameIgnoreCase("seguridadutp"))
                .thenReturn(Optional.of(operador()));

        when(movimientoRepository.save(any(Movimiento.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Movimiento movimiento = service.registrarIncidencia(
                10L,
                new IncidenciaRequest("La placa no coincide con el ticket."));

        assertEquals(TipoMovimiento.INCIDENCIA, movimiento.getTipo());
        assertEquals(
                "La placa no coincide con el ticket.",
                movimiento.getDescripcion());

        assertEquals(EstadoTicket.ACTIVO, ticket.getEstado());
        assertNull(ticket.getFechaHoraSalida());

        verify(auditoriaService).registrar(
                "INCIDENCIA",
                "TICKET",
                10L,
                "La placa no coincide con el ticket.");
    }

    private Ticket ticketActivo() {

        Ticket ticket = new Ticket();
        ticket.setId(10L);
        ticket.setUsuario(propietario);
        ticket.setVehiculo(vehiculo);
        ticket.setEspacio(espacio);
        ticket.setCodigoQr("TCK-X");
        ticket.setFechaHoraIngreso(Instant.now().minusSeconds(3600));
        ticket.setEstado(EstadoTicket.ACTIVO);

        return ticket;
    }

    private Usuario operador() {

        Usuario operador = new Usuario();
        operador.setId(99L);
        operador.setUsername("seguridadutp");
        operador.setActivo(true);

        return operador;
    }
}
