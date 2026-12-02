package com.example.proyecto.controller;

import com.example.proyecto.dto.TicketVista;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.service.EstacionamientoService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/mis-tickets")
@PreAuthorize("hasAuthority('TICKET_PROPIO')")
public class TicketController {

    private final EstacionamientoService estacionamientoService;

    public TicketController(
            EstacionamientoService estacionamientoService) {

        this.estacionamientoService = estacionamientoService;
    }

    @GetMapping
    public String listar(Model model) {

        List<TicketVista> tickets =
                estacionamientoService.listarTicketsPropiosVista();

        TicketVista activo = tickets.stream()
                .filter(ticket -> ticket.estado() == EstadoTicket.ACTIVO)
                .findFirst()
                .orElse(null);

        List<TicketVista> historial = tickets.stream()
                .filter(ticket -> ticket.estado() == EstadoTicket.CERRADO)
                .toList();

        model.addAttribute("activo", activo);
        model.addAttribute("historial", historial);

        return "tickets/listar";
    }
}
