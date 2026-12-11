package com.example.proyecto.seeder;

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
import com.example.proyecto.repository.CampusRepository;
import com.example.proyecto.repository.EspacioRepository;
import com.example.proyecto.repository.MovimientoRepository;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.repository.VehiculoRepository;
import com.example.proyecto.repository.ZonaRepository;
import com.example.proyecto.service.AuditoriaService;
import com.example.proyecto.service.CodigoQrService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;

/**
 * Datos de demostración: campus, zonas, espacios, vehículos y una
 * visita activa. Es idempotente: una segunda ejecución no duplica
 * registros.
 */
@Component
@Profile("dev")
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class DatosDemoSeeder implements CommandLineRunner {

    private final CampusRepository campusRepository;
    private final ZonaRepository zonaRepository;
    private final EspacioRepository espacioRepository;
    private final VehiculoRepository vehiculoRepository;
    private final TicketRepository ticketRepository;
    private final MovimientoRepository movimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CodigoQrService codigoQrService;
    private final AuditoriaService auditoriaService;

    @Override
    @Transactional
    public void run(String... args) {

        log.info("Ejecutando DatosDemoSeeder...");

        Campus limaCentro = campus(
                "Lima Centro",
                "Av. Brasil 1450, Cercado de Lima");

        Campus limaNorte = campus(
                "Lima Norte",
                "Jr. Túpac Amaru 1200, Comas");

        Zona bicicletas = zona(
                limaCentro,
                "Zona Bicicletas",
                TipoVehiculo.BICICLETA);

        Zona scooters = zona(
                limaCentro,
                "Zona Scooters",
                TipoVehiculo.SCOOTER);

        Zona mixtaNorte = zona(
                limaNorte,
                "Zona Mixta Norte",
                TipoVehiculo.SCOOTER);

        // Estacionamiento convencional: separado del de micromovilidad
        Zona automoviles = zona(
                limaCentro,
                "Zona Automóviles",
                TipoVehiculo.AUTOMOVIL);

        Zona motosLineales = zona(
                limaCentro,
                "Zona Motos lineales",
                TipoVehiculo.MOTOCICLETA);

        espacio(automoviles, "LC-AUT-01", EstadoEspacio.LIBRE);
        espacio(automoviles, "LC-AUT-02", EstadoEspacio.LIBRE);
        espacio(motosLineales, "LC-MOT-01", EstadoEspacio.LIBRE);

        Espacio bicicleta1 = espacio(
                bicicletas,
                "LC-BIC-01",
                EstadoEspacio.LIBRE);

        espacio(bicicletas, "LC-BIC-02", EstadoEspacio.LIBRE);

        espacio(scooters, "LC-SCO-01", EstadoEspacio.MANTENIMIENTO);

        espacio(mixtaNorte, "LN-SCO-01", EstadoEspacio.LIBRE);

        Usuario estudiante = usuarioRepository
                .findByUsernameIgnoreCase("estudianteutp")
                .orElse(null);

        if (estudiante == null) {
            log.warn("No se encontró 'estudianteutp'; no se crean vehículos.");
        } else {

            Vehiculo bicicleta = vehiculo(
                    estudiante,
                    "ABC-123",
                    TipoVehiculo.BICICLETA,
                    "Trek",
                    "FX 2",
                    "Rojo");

            vehiculo(
                    estudiante,
                    "SCT-456",
                    TipoVehiculo.SCOOTER,
                    "Xiaomi",
                    "Mi Electric Scooter",
                    "Negro");

            // Pre-registrado por el alumno: pendiente de verificación
            // en garita (sirve para demostrar el flujo de seguridad).
            vehiculo(
                    estudiante,
                    "AUT-321",
                    TipoVehiculo.AUTOMOVIL,
                    "Toyota",
                    "Yaris",
                    "Gris",
                    false);

            visitaActiva(bicicleta, bicicleta1);
        }

        log.info("DatosDemoSeeder finalizado.");
    }

    private Campus campus(String nombre, String direccion) {

        return campusRepository.findByNombreIgnoreCase(nombre)
                .orElseGet(() -> {

                    Campus campus = new Campus();
                    campus.setNombre(nombre);
                    campus.setDireccion(direccion);
                    campus.setActivo(true);

                    Campus guardado = campusRepository.save(campus);

                    auditoriaService.registrar(
                            "SEED",
                            "CAMPUS",
                            guardado.getId(),
                            "Campus de demostración: " + nombre);

                    log.info("Campus creado: {}", nombre);

                    return guardado;
                });
    }

    private Zona zona(
            Campus campus,
            String nombre,
            TipoVehiculo tipo) {

        return zonaRepository
                .findByCampusIdAndNombreIgnoreCase(campus.getId(), nombre)
                .orElseGet(() -> {

                    Zona zona = new Zona();
                    zona.setCampus(campus);
                    zona.setNombre(nombre);
                    zona.setTipoVehiculo(tipo);
                    zona.setActivo(true);

                    Zona guardada = zonaRepository.save(zona);

                    auditoriaService.registrar(
                            "SEED",
                            "ZONA",
                            guardada.getId(),
                            "Zona de demostración: " + nombre);

                    log.info("Zona creada: {}", nombre);

                    return guardada;
                });
    }

    private Espacio espacio(
            Zona zona,
            String codigo,
            EstadoEspacio estado) {

        return espacioRepository
                .findByZonaIdAndCodigoIgnoreCase(zona.getId(), codigo)
                .orElseGet(() -> {

                    Espacio espacio = new Espacio();
                    espacio.setZona(zona);
                    espacio.setCodigo(codigo);
                    espacio.setEstado(estado);

                    Espacio guardado = espacioRepository.save(espacio);

                    auditoriaService.registrar(
                            "SEED",
                            "ESPACIO",
                            guardado.getId(),
                            "Espacio de demostración: " + codigo);

                    log.info("Espacio creado: {}", codigo);

                    return guardado;
                });
    }

    private Vehiculo vehiculo(
            Usuario propietario,
            String seriePlaca,
            TipoVehiculo tipo,
            String marca,
            String modelo,
            String color) {

        return vehiculo(propietario, seriePlaca, tipo, marca, modelo, color, true);
    }

    /**
     * Crea el vehículo solo si no existe. El estado de verificación se
     * fija al crearlo y no se toca en ejecuciones posteriores.
     */
    private Vehiculo vehiculo(
            Usuario propietario,
            String seriePlaca,
            TipoVehiculo tipo,
            String marca,
            String modelo,
            String color,
            boolean verificado) {

        return vehiculoRepository
                .findBySeriePlacaIgnoreCase(seriePlaca)
                .orElseGet(() -> {

                    Vehiculo vehiculo = new Vehiculo();
                    vehiculo.setPropietario(propietario);
                    vehiculo.setTipo(tipo);
                    vehiculo.setSeriePlaca(seriePlaca);
                    vehiculo.setMarca(marca);
                    vehiculo.setModelo(modelo);
                    vehiculo.setColor(color);
                    vehiculo.setActivo(true);
                    vehiculo.setVerificado(verificado);
                    vehiculo.setCodigoQr(codigoQrUnico("VEH"));

                    Vehiculo guardado = vehiculoRepository.save(vehiculo);

                    auditoriaService.registrar(
                            "SEED",
                            "VEHICULO",
                            guardado.getId(),
                            "Vehículo de demostración: " + seriePlaca);

                    log.info("Vehículo creado: {}", seriePlaca);

                    return guardado;
                });
    }

    /**
     * Siembra una visita activa solo si el vehículo no tiene otra y el
     * espacio está libre; marca el espacio como OCUPADO y registra el
     * movimiento de ingreso.
     */
    private void visitaActiva(Vehiculo vehiculo, Espacio espacio) {

        if (ticketRepository.existsByVehiculoIdAndEstado(
                vehiculo.getId(),
                EstadoTicket.ACTIVO)) {

            return;
        }

        if (espacio.getEstado() != EstadoEspacio.LIBRE) {
            return;
        }

        Ticket ticket = new Ticket();
        ticket.setUsuario(vehiculo.getPropietario());
        ticket.setVehiculo(vehiculo);
        ticket.setEspacio(espacio);
        ticket.setCodigoQr(codigoQrUnico("TCK"));
        ticket.setFechaHoraIngreso(Instant.now());
        ticket.setEstado(EstadoTicket.ACTIVO);

        Ticket guardado = ticketRepository.save(ticket);

        espacio.setEstado(EstadoEspacio.OCUPADO);
        espacioRepository.save(espacio);

        Movimiento movimiento = new Movimiento();
        movimiento.setTicket(guardado);
        movimiento.setTipo(TipoMovimiento.INGRESO);
        movimiento.setFechaHora(guardado.getFechaHoraIngreso());
        movimiento.setResponsableUsername("SEEDER");
        movimiento.setDescripcion(
                "Ingreso de demostración, espacio " + espacio.getCodigo());

        movimientoRepository.save(movimiento);

        auditoriaService.registrar(
                "SEED",
                "TICKET",
                guardado.getId(),
                "Visita activa de demostración para " + vehiculo.getSeriePlaca());

        log.info("Visita activa creada: {}", guardado.getCodigoQr());
    }

    private String codigoQrUnico(String prefijo) {

        String codigo;

        do {
            codigo = codigoQrService.generar(prefijo);
        } while (ticketRepository.findByCodigoQr(codigo).isPresent()
                || vehiculoRepository.findByCodigoQr(codigo).isPresent());

        return codigo;
    }
}
