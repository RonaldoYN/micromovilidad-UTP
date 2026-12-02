package com.example.proyecto.exception;

import com.example.proyecto.dto.ApiError;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.servlet.ModelAndView;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejo global de excepciones: responde JSON (ApiError) a las rutas
 * /api/** y renderiza la vista error para el resto de rutas MVC.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public Object manejarExcepcion(
            ResponseStatusException e,
            HttpServletRequest request) {
        int status = e.getStatusCode().value();
        String mensaje = e.getReason();

        return esApi(request)
                ? responder(status, mensaje, request, Map.of())
                : vista(status, mensaje, request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object manejarValidacion(
            MethodArgumentNotValidException e,
            HttpServletRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();

        e.getBindingResult().getFieldErrors().forEach(error -> errores.putIfAbsent(
                error.getField(),
                error.getDefaultMessage()));

        String mensaje = "Existen errores de validación.";

        return esApi(request)
                ? responder(400, mensaje, request, errores)
                : vista(400, mensaje, request, errores);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Object manejarIntegridad(
            DataIntegrityViolationException e,
            HttpServletRequest request) {
        String mensaje = "La operación incumple una restricción de datos.";

        return esApi(request)
                ? responder(409, mensaje, request, Map.of())
                : vista(409, mensaje, request, Map.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Object manejarTipoParametro(
            MethodArgumentTypeMismatchException e,
            HttpServletRequest request) {
        String mensaje = "Valor inválido para el parámetro '" + e.getName() + "'.";

        return esApi(request)
                ? responder(400, mensaje, request, Map.of())
                : vista(400, mensaje, request, Map.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Object manejarParametroFaltante(
            MissingServletRequestParameterException e,
            HttpServletRequest request) {
        String mensaje = "Falta el parámetro requerido '" + e.getParameterName() + "'.";

        return esApi(request)
                ? responder(400, mensaje, request, Map.of())
                : vista(400, mensaje, request, Map.of());
    }

    private boolean esApi(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contexto = request.getContextPath() == null ? "" : request.getContextPath();

        return uri.startsWith(contexto + "/api/");
    }

    private ResponseEntity<ApiError> responder(
            int status,
            String mensaje,
            HttpServletRequest request,
            Map<String, String> errores) {
        ApiError error = new ApiError(
                Instant.now(),
                status,
                mensaje,
                request.getRequestURI(),
                errores);

        return ResponseEntity.status(status).body(error);
    }

    private ModelAndView vista(
            int status,
            String mensaje,
            HttpServletRequest request,
            Map<String, String> errores) {
        ModelAndView mv = new ModelAndView("error");

        mv.setStatus(HttpStatus.valueOf(status));
        mv.addObject("status", status);
        mv.addObject(
                "message",
                mensaje != null ? mensaje : "No se pudo procesar la solicitud.");
        mv.addObject("path", request.getRequestURI());
        mv.addObject("errores", errores);

        return mv;
    }
}
