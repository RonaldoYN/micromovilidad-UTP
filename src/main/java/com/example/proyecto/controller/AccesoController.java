package com.example.proyecto.controller;

import com.example.proyecto.dto.IncidenciaRequest;
import com.example.proyecto.dto.IngresoRequest;
import com.example.proyecto.dto.SalidaRequest;
import com.example.proyecto.model.Movimiento;
import com.example.proyecto.model.Ticket;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.service.BusquedaService;
import com.example.proyecto.service.EspacioService;
import com.example.proyecto.service.EstacionamientoService;
import com.example.proyecto.service.VehiculoService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/acceso")
public class AccesoController {

    private final BusquedaService busquedaService;
    private final EstacionamientoService estacionamientoService;
    private final EspacioService espacioService;
    private final VehiculoService vehiculoService;

    public AccesoController(
            BusquedaService busquedaService,
            EstacionamientoService estacionamientoService,
            EspacioService espacioService,
            VehiculoService vehiculoService) {

        this.busquedaService = busquedaService;
        this.estacionamientoService = estacionamientoService;
        this.espacioService = espacioService;
        this.vehiculoService = vehiculoService;
    }

    @GetMapping("/ingreso")
    @PreAuthorize("hasAuthority('INGRESO_REGISTRAR')")
    public String ingreso(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long vehiculoId,
            Model model) {

        Vehiculo vehiculo = null;

        if (vehiculoId != null) {
            try {
                vehiculo = vehiculoService.obtener(vehiculoId);
            } catch (ResponseStatusException ex) {
                model.addAttribute("error", ex.getReason());
            }
        } else if (!q.isBlank()) {
            vehiculo = busquedaService.buscarVehiculo(q).orElse(null);

            if (vehiculo == null) {
                model.addAttribute(
                        "error",
                        "No se encontró un vehículo con ese dato.");
            }
        }

        model.addAttribute("q", q);
        model.addAttribute("vehiculo", vehiculo);
        model.addAttribute(
                "zonas",
                espacioService.disponibilidadPorZona(
                        null,
                        vehiculo != null ? vehiculo.getTipo() : null));

        return "acceso/ingreso";
    }

    @PostMapping("/ingreso")
    @PreAuthorize("hasAuthority('INGRESO_REGISTRAR')")
    public Object confirmarIngreso(
            @RequestParam Long vehiculoId,
            @RequestParam Long zonaId,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            Ticket ticket = estacionamientoService.registrarIngreso(
                    new IngresoRequest(vehiculoId, zonaId));

            String mensaje = "Ingreso registrado. Ticket "
                    + ticket.getCodigoQr()
                    + " · espacio "
                    + ticket.getEspacio().getCodigo();

            if (ajax) {
                return AjaxUtil.ok(mensaje);
            }

            redirect.addFlashAttribute("mensaje", mensaje);

            redirect.addFlashAttribute(
                    "ticketGenerado",
                    ticket.getCodigoQr());

            redirect.addFlashAttribute(
                    "ticketEspacio",
                    ticket.getEspacio().getCodigo());

        } catch (ResponseStatusException ex) {

            if (ajax) {
                return AjaxUtil.error(ex.getReason());
            }

            redirect.addFlashAttribute("error", ex.getReason());
        }

        return "redirect:/acceso/ingreso";
    }

    @GetMapping("/salida")
    @PreAuthorize("hasAuthority('SALIDA_REGISTRAR')")
    public String salida(
            @RequestParam(defaultValue = "") String q,
            Model model) {

        Ticket ticket = null;

        if (!q.isBlank()) {
            ticket = busquedaService.buscarTicketActivo(q).orElse(null);

            if (ticket == null) {
                model.addAttribute(
                        "error",
                        "No se encontró un ticket activo con ese dato.");
            }
        }

        model.addAttribute("q", q);
        model.addAttribute("ticket", ticket);

        return "acceso/salida";
    }

    @PostMapping("/salida")
    @PreAuthorize("hasAuthority('SALIDA_REGISTRAR')")
    public Object confirmarSalida(
            @RequestParam String codigoQr,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            Ticket ticket = estacionamientoService.registrarSalida(
                    new SalidaRequest(codigoQr));

            String mensaje = "Salida registrada. El espacio "
                    + ticket.getEspacio().getCodigo()
                    + " quedó libre.";

            if (ajax) {
                return AjaxUtil.ok(mensaje);
            }

            redirect.addFlashAttribute("mensaje", mensaje);

        } catch (ResponseStatusException ex) {

            if (ajax) {
                return AjaxUtil.error(ex.getReason());
            }

            redirect.addFlashAttribute("error", ex.getReason());
        }

        return "redirect:/acceso/salida";
    }

    @PostMapping("/incidencia")
    @PreAuthorize("hasAuthority('INCIDENCIA_REGISTRAR')")
    public Object registrarIncidencia(
            @RequestParam Long ticketId,
            @RequestParam String descripcion,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            Movimiento movimiento = estacionamientoService.registrarIncidencia(
                    ticketId,
                    new IncidenciaRequest(descripcion));

            String mensaje = "Incidencia registrada. El ticket sigue activo.";

            if (ajax) {
                return AjaxUtil.ok(mensaje);
            }

            redirect.addFlashAttribute("mensaje", mensaje);

            return "redirect:/acceso/salida?q="
                    + movimiento.getTicket().getCodigoQr();

        } catch (ResponseStatusException ex) {

            if (ajax) {
                return AjaxUtil.error(ex.getReason());
            }

            redirect.addFlashAttribute("error", ex.getReason());
            return "redirect:/acceso/salida";
        }
    }

    @GetMapping("/buscar")
    @PreAuthorize("hasAuthority('CONTINGENCIA_BUSCAR')")
    public String buscar(
            @RequestParam(defaultValue = "") String q,
            Model model) {

        model.addAttribute("consulta", q);
        model.addAttribute("resultados", busquedaService.buscar(q));

        return "acceso/buscar";
    }
}
