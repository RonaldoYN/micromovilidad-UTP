package com.example.proyecto.controller;

import com.example.proyecto.enums.TipoMovimiento;
import com.example.proyecto.service.CampusService;
import com.example.proyecto.service.ReporteService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
@RequestMapping("/reportes")
@PreAuthorize("hasAuthority('REPORTE_LISTAR')")
public class ReporteController {

    private final ReporteService reporteService;
    private final CampusService campusService;

    public ReporteController(
            ReporteService reporteService,
            CampusService campusService) {

        this.reporteService = reporteService;
        this.campusService = campusService;
    }

    @GetMapping("/ocupacion")
    public String ocupacion(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,

            @RequestParam(required = false) Long campusId,
            Model model) {

        model.addAttribute(
                "resumen",
                reporteService.resumenOcupacion(desde, hasta, campusId));

        model.addAttribute("campus", campusService.listar());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("campusId", campusId);

        return "reportes/ocupacion";
    }

    @GetMapping("/movimientos")
    public String movimientos(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,

            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) TipoMovimiento tipo,
            Model model) {

        model.addAttribute(
                "movimientos",
                reporteService.movimientos(desde, hasta, campusId, tipo));

        model.addAttribute("campus", campusService.listar());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("campusId", campusId);
        model.addAttribute("tipo", tipo);
        model.addAttribute("tipos", TipoMovimiento.values());

        return "reportes/movimientos";
    }
}
