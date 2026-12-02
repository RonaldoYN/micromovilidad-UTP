package com.example.proyecto.repository;

import com.example.proyecto.model.Campus;
import com.example.proyecto.model.Espacio;
import com.example.proyecto.model.Movimiento;
import com.example.proyecto.model.Ticket;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.model.Zona;

import org.junit.jupiter.api.Test;
import org.springframework.data.repository.query.parser.PartTree;

import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Valida que los nombres de las consultas derivadas de Spring Data
 * correspondan a propiedades reales de las entidades. No necesita
 * base de datos: detecta errores de tipeo antes de arrancar.
 */
class RepositoriosConsultasTest {

    @Test
    void debeResolverConsultasDeCampus() {
        assertAll(
                () -> consulta("findAllByOrderByNombreAsc", Campus.class),
                () -> consulta("findByActivoTrueOrderByNombreAsc", Campus.class),
                () -> consulta("findByNombreIgnoreCase", Campus.class),
                () -> consulta("existsByNombreIgnoreCase", Campus.class),
                () -> consulta("existsByNombreIgnoreCaseAndIdNot", Campus.class));
    }

    @Test
    void debeResolverConsultasDeZona() {
        assertAll(
                () -> consulta("findByCampusIdOrderByNombreAsc", Zona.class),
                () -> consulta(
                        "findByActivoTrueAndCampusActivoTrueOrderByCampusNombreAscNombreAsc",
                        Zona.class),
                () -> consulta("findByCampusIdAndNombreIgnoreCase", Zona.class),
                () -> consulta("existsByCampusIdAndNombreIgnoreCase", Zona.class),
                () -> consulta(
                        "existsByCampusIdAndNombreIgnoreCaseAndIdNot",
                        Zona.class),
                () -> consulta("countByCampusId", Zona.class));
    }

    @Test
    void debeResolverConsultasDeEspacio() {
        assertAll(
                () -> consulta("findByZonaIdOrderByCodigoAsc", Espacio.class),
                () -> consulta("findByZonaIdAndCodigoIgnoreCase", Espacio.class),
                () -> consulta("existsByZonaIdAndCodigoIgnoreCase", Espacio.class),
                () -> consulta(
                        "existsByZonaIdAndCodigoIgnoreCaseAndIdNot",
                        Espacio.class),
                () -> consulta("countByZonaIdAndEstado", Espacio.class),
                () -> consulta("countByZonaId", Espacio.class));
    }

    @Test
    void debeResolverConsultasDeVehiculo() {
        assertAll(
                () -> consulta("findAllByOrderBySeriePlacaAsc", Vehiculo.class),
                () -> consulta(
                        "findByPropietarioIdOrderBySeriePlacaAsc",
                        Vehiculo.class),
                () -> consulta(
                        "findBySeriePlacaContainingIgnoreCase",
                        Vehiculo.class),
                () -> consulta(
                        "findByPropietarioDocumentoIgnoreCase",
                        Vehiculo.class),
                () -> consulta("findBySeriePlacaIgnoreCase", Vehiculo.class),
                () -> consulta("findByCodigoQr", Vehiculo.class),
                () -> consulta("existsBySeriePlacaIgnoreCase", Vehiculo.class),
                () -> consulta(
                        "existsBySeriePlacaIgnoreCaseAndIdNot",
                        Vehiculo.class),
                () -> consulta(
                        "countByPropietarioIdAndActivoTrue",
                        Vehiculo.class));
    }

    @Test
    void debeResolverConsultasDeTicket() {
        assertAll(
                () -> consulta("findByCodigoQr", Ticket.class),
                () -> consulta("findByVehiculoIdAndEstado", Ticket.class),
                () -> consulta("findByEspacioIdAndEstado", Ticket.class),
                () -> consulta(
                        "findByUsuarioIdOrderByFechaHoraIngresoDesc",
                        Ticket.class),
                () -> consulta(
                        "findByEstadoAndFechaHoraSalidaBetween",
                        Ticket.class),
                () -> consulta("findByUsuarioIdAndEstado", Ticket.class),
                () -> consulta("countByEstado", Ticket.class),
                () -> consulta(
                        "countByEstadoAndEspacioZonaCampusId",
                        Ticket.class),
                () -> consulta("existsByVehiculoIdAndEstado", Ticket.class),
                () -> consulta("existsByEspacioIdAndEstado", Ticket.class),
                () -> consulta("existsByEstadoAndEspacioZonaId", Ticket.class),
                () -> consulta(
                        "existsByEstadoAndEspacioZonaCampusId",
                        Ticket.class),
                () -> consulta("existsByEspacioId", Ticket.class),
                () -> consulta("existsByEspacioZonaId", Ticket.class),
                () -> consulta("existsByVehiculoId", Ticket.class));
    }

    @Test
    void debeResolverConsultasDeMovimiento() {
        assertAll(
                () -> consulta(
                        "findByTicketIdOrderByFechaHoraAsc",
                        Movimiento.class),
                () -> consulta(
                        "findByTipoOrderByFechaHoraDesc",
                        Movimiento.class),
                () -> consulta(
                        "findByFechaHoraBetweenOrderByFechaHoraDesc",
                        Movimiento.class),
                () -> consulta(
                        "findByTipoAndFechaHoraBetweenOrderByFechaHoraDesc",
                        Movimiento.class),
                () -> consulta("countByTipo", Movimiento.class),
                () -> consulta(
                        "countByTipoAndFechaHoraBetween",
                        Movimiento.class),
                () -> consulta("existsByTicketIdAndTipo", Movimiento.class));
    }

    @Test
    void debeResolverConsultasDeUsuario() {
        assertAll(
                () -> consulta("existsByCorreoIgnoreCase", Usuario.class),
                () -> consulta("existsByUsernameIgnoreCase", Usuario.class),
                () -> consulta(
                        "existsByCorreoIgnoreCaseAndIdNot",
                        Usuario.class),
                () -> consulta(
                        "existsByUsernameIgnoreCaseAndIdNot",
                        Usuario.class),
                () -> consulta("findByUsernameIgnoreCase", Usuario.class),
                () -> consulta("findByDocumentoIgnoreCase", Usuario.class),
                () -> consulta("findByCorreoIgnoreCase", Usuario.class),
                () -> consulta("countByActivoTrue", Usuario.class),
                () -> consulta("countByActivoFalse", Usuario.class));
    }

    private void consulta(String metodo, Class<?> entidad) {
        new PartTree(metodo, entidad);
    }
}
