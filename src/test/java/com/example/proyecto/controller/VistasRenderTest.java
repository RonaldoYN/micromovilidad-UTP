package com.example.proyecto.controller;

import com.example.proyecto.config.FormatoUtils;
import com.example.proyecto.dto.IngresoPorHora;
import com.example.proyecto.dto.MovimientoVista;
import com.example.proyecto.dto.ResumenDisponibilidad;
import com.example.proyecto.dto.ResumenReporte;
import com.example.proyecto.dto.ResultadoBusqueda;
import com.example.proyecto.dto.TicketVista;
import com.example.proyecto.dto.ZonaDisponibilidad;
import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.enums.TipoMovimiento;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Campus;
import com.example.proyecto.model.Espacio;
import com.example.proyecto.model.Ticket;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.model.Zona;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.service.BusquedaService;
import com.example.proyecto.service.CampusService;
import com.example.proyecto.service.EspacioService;
import com.example.proyecto.service.EstacionamientoService;
import com.example.proyecto.service.ReporteService;
import com.example.proyecto.service.VehiculoService;
import com.example.proyecto.service.ZonaService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifica que las vistas reales se rendericen con los datos que
 * entregan los controladores, sin necesitar PostgreSQL.
 */
@WebMvcTest(controllers = {
        CampusController.class,
        ZonaController.class,
        EspacioController.class,
        VehiculoController.class,
        GestionVehiculoController.class,
        MonitoreoController.class,
        AccesoController.class,
        TicketController.class,
        ReporteController.class})
@AutoConfigureMockMvc(addFilters = false)
@Import(FormatoUtils.class)
@WithMockUser(authorities = {
        "CAMPUS_GESTIONAR",
        "ZONA_GESTIONAR",
        "ESPACIO_GESTIONAR",
        "VEHICULO_PROPIO",
        "VEHICULO_GESTIONAR",
        "DISPONIBILIDAD_LISTAR",
        "INGRESO_REGISTRAR",
        "SALIDA_REGISTRAR",
        "CONTINGENCIA_BUSCAR",
        "TICKET_PROPIO",
        "REPORTE_LISTAR"})
class VistasRenderTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CampusService campusService;

    @MockitoBean
    private ZonaService zonaService;

    @MockitoBean
    private EspacioService espacioService;

    @MockitoBean
    private VehiculoService vehiculoService;

    @MockitoBean
    private EstacionamientoService estacionamientoService;

    @MockitoBean
    private BusquedaService busquedaService;

    @MockitoBean
    private ReporteService reporteService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    private Campus campus() {
        Campus campus = new Campus();
        campus.setId(1L);
        campus.setNombre("Lima Centro");
        campus.setDireccion("Av. Brasil 1450");
        campus.setActivo(true);
        return campus;
    }

    private Zona zona() {
        Zona zona = new Zona();
        zona.setId(2L);
        zona.setCampus(campus());
        zona.setNombre("Zona Bicicletas");
        zona.setTipoVehiculo(TipoVehiculo.BICICLETA);
        zona.setActivo(true);
        return zona;
    }

    private Espacio espacio() {
        Espacio espacio = new Espacio();
        espacio.setId(3L);
        espacio.setZona(zona());
        espacio.setCodigo("LC-BIC-01");
        espacio.setEstado(EstadoEspacio.LIBRE);
        return espacio;
    }

    private Vehiculo vehiculo() {
        Usuario propietario = new Usuario();
        propietario.setId(9L);
        propietario.setNombres("Ana");
        propietario.setApellidos("Pérez");
        propietario.setDocumento("70551234");
        propietario.setUsername("ana");
        propietario.setActivo(true);

        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setId(4L);
        vehiculo.setPropietario(propietario);
        vehiculo.setTipo(TipoVehiculo.BICICLETA);
        vehiculo.setSeriePlaca("ABC-123");
        vehiculo.setMarca("Trek");
        vehiculo.setModelo("FX 2");
        vehiculo.setColor("Rojo");
        vehiculo.setActivo(true);
        vehiculo.setCodigoQr("VEH-PRUEBA");
        return vehiculo;
    }

    private Ticket ticket() {
        Ticket ticket = new Ticket();
        ticket.setId(5L);
        ticket.setUsuario(vehiculo().getPropietario());
        ticket.setVehiculo(vehiculo());
        ticket.setEspacio(espacio());
        ticket.setCodigoQr("TCK-PRUEBA");
        ticket.setFechaHoraIngreso(Instant.now());
        ticket.setEstado(EstadoTicket.ACTIVO);
        return ticket;
    }

    private ResumenDisponibilidad resumen() {
        return new ResumenDisponibilidad(4, 2, 1, 1, 33, false);
    }

    @Test
    void debeRenderizarCampus() throws Exception {

        when(campusService.listar()).thenReturn(List.of(campus()));
        when(zonaService.contarPorCampus(1L)).thenReturn(1L);

        mockMvc.perform(get("/campus"))
                .andExpect(status().isOk())
                .andExpect(view().name("campus/listar"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lima Centro")));
    }

    @Test
    void debeRenderizarZonas() throws Exception {

        when(zonaService.listar((Long) null)).thenReturn(List.of(zona()));
        when(campusService.listar()).thenReturn(List.of(campus()));
        when(espacioService.contarPorZona(2L)).thenReturn(2L);
        when(espacioService.contarPorZonaYEstado(2L, EstadoEspacio.LIBRE)).thenReturn(1L);

        mockMvc.perform(get("/zonas"))
                .andExpect(status().isOk())
                .andExpect(view().name("zonas/listar"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Zona Bicicletas")));
    }

    @Test
    void debeRenderizarEspacios() throws Exception {

        when(espacioService.listar((Long) null)).thenReturn(List.of(espacio()));
        when(espacioService.resumenDisponibilidad(null, null, null)).thenReturn(resumen());
        when(zonaService.listar((Long) null)).thenReturn(List.of(zona()));

        mockMvc.perform(get("/espacios"))
                .andExpect(status().isOk())
                .andExpect(view().name("espacios/listar"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("LC-BIC-01")));
    }

    @Test
    void debeRenderizarMisVehiculosConQr() throws Exception {

        when(vehiculoService.listarPropios()).thenReturn(List.of(vehiculo()));

        mockMvc.perform(get("/mis-vehiculos"))
                .andExpect(status().isOk())
                .andExpect(view().name("vehiculos/listar"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ABC-123")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/qr/VEH-PRUEBA")));
    }

    @Test
    void debeRenderizarGestionDeVehiculosConPendientes() throws Exception {

        Vehiculo pendiente = vehiculo();
        pendiente.setVerificado(false);

        when(vehiculoService.listarPendientes()).thenReturn(List.of(pendiente));

        mockMvc.perform(get("/vehiculos").param("pendientes", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("vehiculos/gestion"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ABC-123")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Pendiente")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Verificar")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Estacionamiento de micromovilidad")));
    }

    @Test
    void debeRenderizarMonitoreo() throws Exception {

        when(espacioService.resumenDisponibilidad(null, null, null)).thenReturn(resumen());
        when(espacioService.buscar(null, null, null)).thenReturn(List.of(espacio()));
        when(campusService.listarActivos()).thenReturn(List.of(campus()));

        mockMvc.perform(get("/monitoreo"))
                .andExpect(status().isOk())
                .andExpect(view().name("monitoreo/index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("LC-BIC-01")));
    }

    @Test
    void debeRenderizarDisponibilidad() throws Exception {

        when(espacioService.disponibilidadPorZona(null, null)).thenReturn(List.of(
                new ZonaDisponibilidad(
                        2L,
                        "Zona Bicicletas",
                        "Lima Centro",
                        TipoVehiculo.BICICLETA,
                        2,
                        1,
                        1,
                        0,
                        50)));

        when(campusService.listarActivos()).thenReturn(List.of(campus()));

        mockMvc.perform(get("/disponibilidad"))
                .andExpect(status().isOk())
                .andExpect(view().name("monitoreo/disponibilidad"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Zona Bicicletas")));
    }

    @Test
    void debeRenderizarIngresoConVehiculo() throws Exception {

        when(busquedaService.buscarVehiculo("ABC-123"))
                .thenReturn(Optional.of(vehiculo()));

        when(espacioService.disponibilidadPorZona(null, TipoVehiculo.BICICLETA))
                .thenReturn(List.of(new ZonaDisponibilidad(
                        2L,
                        "Zona Bicicletas",
                        "Lima Centro",
                        TipoVehiculo.BICICLETA,
                        2,
                        1,
                        1,
                        0,
                        50)));

        mockMvc.perform(get("/acceso/ingreso").param("q", "ABC-123"))
                .andExpect(status().isOk())
                .andExpect(view().name("acceso/ingreso"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ana")));
    }

    @Test
    void debeRenderizarSalidaConTicket() throws Exception {

        when(busquedaService.buscarTicketActivo("TCK-PRUEBA"))
                .thenReturn(Optional.of(ticket()));

        mockMvc.perform(get("/acceso/salida").param("q", "TCK-PRUEBA"))
                .andExpect(status().isOk())
                .andExpect(view().name("acceso/salida"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("TCK-PRUEBA")));
    }

    @Test
    void debeRenderizarBusquedaAsistida() throws Exception {

        when(busquedaService.buscar("70551234")).thenReturn(List.of(
                new ResultadoBusqueda(
                        4L,
                        "70551234",
                        "Ana Pérez",
                        "ABC-123 (BICICLETA)",
                        "Sin visita activa",
                        null)));

        mockMvc.perform(get("/acceso/buscar").param("q", "70551234"))
                .andExpect(status().isOk())
                .andExpect(view().name("acceso/buscar"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ana Pérez")));
    }

    @Test
    void debeRenderizarMisTickets() throws Exception {

        when(estacionamientoService.listarTicketsPropiosVista()).thenReturn(List.of(
                new TicketVista(
                        "TCK-PRUEBA",
                        "Lima Centro",
                        "Zona Bicicletas",
                        "LC-BIC-01",
                        "01/12/2026 10:00",
                        "—",
                        "—",
                        EstadoTicket.ACTIVO),
                new TicketVista(
                        "TCK-ANTIGUO",
                        "Lima Norte",
                        "Zona Norte",
                        "LN-01",
                        "30/11/2026 09:00",
                        "30/11/2026 10:30",
                        "1 h 30 min",
                        EstadoTicket.CERRADO)));

        mockMvc.perform(get("/mis-tickets"))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/listar"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("TCK-PRUEBA")));
    }

    @Test
    void debeRenderizarReporteDeOcupacion() throws Exception {

        when(reporteService.resumenOcupacion(null, null, null)).thenReturn(
                new ResumenReporte(
                        10,
                        8,
                        2,
                        35,
                        "1 h 20 min",
                        5,
                        List.of(new IngresoPorHora("09:00", 5, 100)),
                        List.of()));

        when(campusService.listar()).thenReturn(List.of(campus()));

        mockMvc.perform(get("/reportes/ocupacion"))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/ocupacion"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("09:00")));
    }

    @Test
    void debeRenderizarReporteDeMovimientos() throws Exception {

        when(reporteService.movimientos(null, null, null, null)).thenReturn(List.of(
                new MovimientoVista(
                        "01/12/2026 10:00",
                        TipoMovimiento.INGRESO,
                        "TCK-PRUEBA",
                        "ABC-123",
                        "seguridadutp",
                        "Ingreso a Zona Bicicletas")));

        when(campusService.listar()).thenReturn(List.of(campus()));

        mockMvc.perform(get("/reportes/movimientos"))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/movimientos"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("seguridadutp")));
    }

    @Test
    void debeCrearCampusPorAjaxYResponderJson() throws Exception {

        when(campusService.crear(any())).thenReturn(campus());

        mockMvc.perform(post("/campus")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .param("nombre", "Lima Sur")
                        .param("direccion", "Av. Los Héroes 100"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.mensaje").value("Campus registrado correctamente."));
    }

    @Test
    void debeResponderErrorJsonAlDuplicarCampus() throws Exception {

        when(campusService.crear(any())).thenThrow(
                new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ya existe un campus con ese nombre."));

        mockMvc.perform(post("/campus")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .param("nombre", "Lima Centro")
                        .param("direccion", "Av. Brasil 1450"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false))
                .andExpect(jsonPath("$.global[0]")
                        .value("Ya existe un campus con ese nombre."));
    }

    @Test
    void debeMantenerRedireccionSinAjax() throws Exception {

        when(campusService.crear(any())).thenReturn(campus());

        mockMvc.perform(post("/campus")
                        .param("nombre", "Lima Sur")
                        .param("direccion", "Av. Los Héroes 100"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/campus"));
    }

    @Test
    void debeConfirmarIngresoPorAjax() throws Exception {

        when(estacionamientoService.registrarIngreso(any()))
                .thenReturn(ticket());

        mockMvc.perform(post("/acceso/ingreso")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .param("vehiculoId", "4")
                        .param("zonaId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("TCK-PRUEBA")));
    }
}
