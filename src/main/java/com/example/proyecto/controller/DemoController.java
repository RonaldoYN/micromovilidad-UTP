package com.example.proyecto.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Vistas provisionales con datos de demostración (sin BD).
 * Reemplazar por controladores reales al implementar F1-F5.
 */
@Controller
public class DemoController {

    @ModelAttribute("permisos")
    public Set<String> permisos(Authentication auth) {
        if (auth == null) {
            return Set.of();
        }

        return auth.getAuthorities()
                .stream()
                .map(autoridad -> autoridad.getAuthority())
                .collect(Collectors.toSet());
    }

    @GetMapping("/mis-vehiculos")
    public String misVehiculos(Model model) {
        model.addAttribute("vehiculos", List.of(
                Map.of(
                        "id", 1,
                        "serie", "ABC-123",
                        "tipo", "BICICLETA",
                        "marca", "Trek",
                        "color", "Rojo",
                        "activo", true),
                Map.of(
                        "id", 2,
                        "serie", "SCT-456",
                        "tipo", "SCOOTER",
                        "marca", "Xiaomi",
                        "color", "Negro",
                        "activo", true)));

        return "vehiculos/listar";
    }

    @GetMapping("/campus")
    public String campus(Model model) {
        model.addAttribute("campus", List.of(
                Map.of(
                        "id", 1,
                        "nombre", "Lima Centro",
                        "direccion", "Av. Brasil 1450, Cercado de Lima",
                        "zonas", 2,
                        "activo", true),
                Map.of(
                        "id", 2,
                        "nombre", "Lima Norte",
                        "direccion", "Jr. Túpac Amaru 1200, Comas",
                        "zonas", 1,
                        "activo", true)));

        return "campus/listar";
    }

    @GetMapping("/zonas")
    public String zonas(Model model) {
        model.addAttribute("zonas", List.of(
                Map.of(
                        "id", 1,
                        "nombre", "Zona Bicicletas",
                        "campus", "Lima Centro",
                        "tipo", "BICICLETA",
                        "espacios", 2,
                        "libres", 1,
                        "activo", true),
                Map.of(
                        "id", 2,
                        "nombre", "Zona Scooters",
                        "campus", "Lima Centro",
                        "tipo", "SCOOTER",
                        "espacios", 1,
                        "libres", 0,
                        "activo", true),
                Map.of(
                        "id", 3,
                        "nombre", "Zona Mixta Norte",
                        "campus", "Lima Norte",
                        "tipo", "SCOOTER",
                        "espacios", 1,
                        "libres", 1,
                        "activo", true)));

        return "zonas/listar";
    }

    @GetMapping("/espacios")
    public String espacios(Model model) {
        model.addAttribute("espacios", List.of(
                Map.of(
                        "id", 1,
                        "codigo", "LC-BIC-01",
                        "zona", "Zona Bicicletas",
                        "campus", "Lima Centro",
                        "estado", "OCUPADO"),
                Map.of(
                        "id", 2,
                        "codigo", "LC-BIC-02",
                        "zona", "Zona Bicicletas",
                        "campus", "Lima Centro",
                        "estado", "LIBRE"),
                Map.of(
                        "id", 3,
                        "codigo", "LC-SCO-01",
                        "zona", "Zona Scooters",
                        "campus", "Lima Centro",
                        "estado", "MANTENIMIENTO"),
                Map.of(
                        "id", 4,
                        "codigo", "LN-SCO-01",
                        "zona", "Zona Mixta Norte",
                        "campus", "Lima Norte",
                        "estado", "LIBRE")));

        return "espacios/listar";
    }

    @GetMapping("/disponibilidad")
    public String disponibilidad(Model model) {
        model.addAttribute("campusSel", "Lima Centro");
        model.addAttribute("zonas", List.of(
                Map.of(
                        "nombre", "Zona Bicicletas",
                        "tipo", "BICICLETA",
                        "total", 2,
                        "libres", 1,
                        "ocupados", 1,
                        "mantenimiento", 0,
                        "porcentaje", 50),
                Map.of(
                        "nombre", "Zona Scooters",
                        "tipo", "SCOOTER",
                        "total", 1,
                        "libres", 0,
                        "ocupados", 0,
                        "mantenimiento", 1,
                        "porcentaje", 0)));

        return "monitoreo/disponibilidad";
    }

    @GetMapping("/monitoreo")
    public String monitoreo(Model model) {
        model.addAttribute("libres", 2);
        model.addAttribute("ocupados", 1);
        model.addAttribute("mantenimiento", 1);
        model.addAttribute("porcentaje", 33);
        model.addAttribute("saturado", false);

        model.addAttribute("espacios", List.of(
                Map.of("codigo", "LC-BIC-01", "estado", "OCUPADO"),
                Map.of("codigo", "LC-BIC-02", "estado", "LIBRE"),
                Map.of("codigo", "LC-SCO-01", "estado", "MANTENIMIENTO"),
                Map.of("codigo", "LN-SCO-01", "estado", "LIBRE")));

        return "monitoreo/index";
    }

    @GetMapping("/acceso/ingreso")
    public String ingreso(
            @RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("q", q);

        model.addAttribute("vehiculo", Map.of(
                "serie", "ABC-123",
                "tipo", "BICICLETA",
                "marca", "Trek",
                "color", "Rojo",
                "propietario", "Ana Pérez",
                "documento", "70551234",
                "correo", "ana.perez@utp.edu.pe"));

        model.addAttribute("zonas", List.of(
                Map.of("nombre", "Zona Bicicletas", "libres", 1),
                Map.of("nombre", "Zona Scooters", "libres", 0)));

        return "acceso/ingreso";
    }

    @GetMapping("/acceso/salida")
    public String salida(
            @RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("q", q);

        model.addAttribute("ticket", Map.of(
                "codigo", "TCK-2026-0042",
                "propietario", "Ana Pérez",
                "documento", "70551234",
                "vehiculo", "ABC-123 (Trek, Rojo)",
                "zona", "Zona Bicicletas",
                "espacio", "LC-BIC-01",
                "ingreso", "21/11/2026 09:15",
                "campus", "Lima Centro"));

        return "acceso/salida";
    }

    @GetMapping("/acceso/buscar")
    public String buscar(
            @RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("consulta", q);
        model.addAttribute("resultados", List.of(
                Map.of(
                        "documento", "70551234",
                        "nombre", "Ana Pérez",
                        "vehiculo", "ABC-123 (BICICLETA)",
                        "estado", "Sin visita activa"),
                Map.of(
                        "documento", "70998877",
                        "nombre", "Luis Gómez",
                        "vehiculo", "SCT-456 (SCOOTER)",
                        "estado", "Visita activa: TCK-2026-0041")));

        return "acceso/buscar";
    }

    @GetMapping("/mis-tickets")
    public String misTickets(Model model) {
        model.addAttribute("activo", Map.of(
                "codigo", "TCK-2026-0042",
                "campus", "Lima Centro",
                "zona", "Zona Bicicletas",
                "espacio", "LC-BIC-01",
                "ingreso", "21/11/2026 09:15",
                "estado", "ACTIVO"));

        model.addAttribute("historial", List.of(
                Map.of(
                        "codigo", "TCK-2026-0038",
                        "campus", "Lima Centro",
                        "ingreso", "20/11/2026 14:02",
                        "salida", "20/11/2026 16:40",
                        "duracion", "2 h 38 min",
                        "estado", "CERRADO"),
                Map.of(
                        "codigo", "TCK-2026-0031",
                        "campus", "Lima Norte",
                        "ingreso", "18/11/2026 08:10",
                        "salida", "18/11/2026 09:05",
                        "duracion", "55 min",
                        "estado", "CERRADO")));

        return "tickets/listar";
    }

    @GetMapping("/reportes/ocupacion")
    public String reporteOcupacion(Model model) {
        model.addAttribute("totalIngresos", 24);
        model.addAttribute("totalSalidas", 21);
        model.addAttribute("activas", 3);
        model.addAttribute("ocupacionActual", 60);
        model.addAttribute("promedioDuracion", "1 h 47 min");

        model.addAttribute("porHora", List.of(
                Map.of("hora", "08:00", "ingresos", 4),
                Map.of("hora", "09:00", "ingresos", 7),
                Map.of("hora", "10:00", "ingresos", 5),
                Map.of("hora", "11:00", "ingresos", 3),
                Map.of("hora", "12:00", "ingresos", 2),
                Map.of("hora", "13:00", "ingresos", 3)));

        return "reportes/ocupacion";
    }

    @GetMapping("/reportes/movimientos")
    public String reporteMovimientos(Model model) {
        model.addAttribute("movimientos", List.of(
                Map.of(
                        "fecha", "21/11/2026 09:15",
                        "tipo", "INGRESO",
                        "ticket", "TCK-2026-0042",
                        "vehiculo", "ABC-123",
                        "responsable", "operador1"),
                Map.of(
                        "fecha", "21/11/2026 08:50",
                        "tipo", "SALIDA",
                        "ticket", "TCK-2026-0040",
                        "vehiculo", "SCT-456",
                        "responsable", "operador1"),
                Map.of(
                        "fecha", "20/11/2026 16:40",
                        "tipo", "SALIDA",
                        "ticket", "TCK-2026-0038",
                        "vehiculo", "ABC-123",
                        "responsable", "operador2"),
                Map.of(
                        "fecha", "20/11/2026 11:22",
                        "tipo", "INCIDENCIA",
                        "ticket", "TCK-2026-0036",
                        "vehiculo", "SCT-777",
                        "responsable", "operador2")));

        return "reportes/movimientos";
    }
}
