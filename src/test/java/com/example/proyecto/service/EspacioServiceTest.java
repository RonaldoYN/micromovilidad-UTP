package com.example.proyecto.service;

import com.example.proyecto.dto.EspacioRequest;
import com.example.proyecto.dto.ResumenDisponibilidad;
import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Campus;
import com.example.proyecto.model.Espacio;
import com.example.proyecto.model.Zona;
import com.example.proyecto.repository.EspacioRepository;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.ZonaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EspacioServiceTest {

    @Mock
    private EspacioRepository espacioRepository;

    @Mock
    private ZonaRepository zonaRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private EspacioService service;

    private Zona zona;
    private Espacio espacio;

    @BeforeEach
    void setUp() {

        Campus campus = new Campus();
        campus.setId(1L);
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
    }

    @Test
    void debeRechazarCodigoDuplicadoEnLaZona() {

        when(zonaRepository.findById(2L))
                .thenReturn(Optional.of(zona));

        when(espacioRepository.existsByZonaIdAndCodigoIgnoreCase(
                2L,
                "LC-BIC-01"))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.crear(new EspacioRequest(2L, "LC-BIC-01")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(espacioRepository, never()).save(any());
    }

    @Test
    void debeRechazarMantenimientoDeEspacioOcupado() {

        espacio.setEstado(EstadoEspacio.OCUPADO);

        when(espacioRepository.findById(3L))
                .thenReturn(Optional.of(espacio));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.cambiarEstado(
                        3L,
                        EstadoEspacio.MANTENIMIENTO));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(espacioRepository, never()).save(any());
    }

    @Test
    void noDebePermitirMarcarOcupadoManualmente() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.cambiarEstado(3L, EstadoEspacio.OCUPADO));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(espacioRepository, never()).findById(any());
    }

    @Test
    void debeCalcularResumenDeDisponibilidad() {

        when(espacioRepository.contarPorEstado(null, null, null))
                .thenReturn(List.<Object[]>of(
                        new Object[]{EstadoEspacio.LIBRE, 1L},
                        new Object[]{EstadoEspacio.OCUPADO, 2L},
                        new Object[]{EstadoEspacio.MANTENIMIENTO, 1L}));

        ResumenDisponibilidad resumen =
                service.resumenDisponibilidad(null, null, null);

        assertEquals(4, resumen.total());
        assertEquals(1, resumen.libres());
        assertEquals(2, resumen.ocupados());
        assertEquals(1, resumen.mantenimiento());
        assertEquals(67, resumen.porcentajeOcupacion());
        assertFalse(resumen.saturado());
    }

    @Test
    void debeMarcarSaturacionSinEspaciosLibres() {

        when(espacioRepository.contarPorEstado(1L, null, TipoVehiculo.BICICLETA))
                .thenReturn(List.<Object[]>of(
                        new Object[]{EstadoEspacio.OCUPADO, 2L},
                        new Object[]{EstadoEspacio.MANTENIMIENTO, 1L}));

        ResumenDisponibilidad resumen = service.resumenDisponibilidad(
                1L,
                null,
                TipoVehiculo.BICICLETA);

        assertEquals(3, resumen.total());
        assertEquals(0, resumen.libres());
        assertEquals(2, resumen.ocupados());
        assertEquals(1, resumen.mantenimiento());
        assertEquals(100, resumen.porcentajeOcupacion());
        assertTrue(resumen.saturado());
    }
}
