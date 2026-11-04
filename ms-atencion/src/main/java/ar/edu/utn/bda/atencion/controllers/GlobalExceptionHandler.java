package ar.edu.utn.bda.atencion.controllers;

import ar.edu.utn.bda.atencion.services.AccesoProhibidoException;
import ar.edu.utn.bda.atencion.services.SolicitudInvalidaException;
import ar.edu.utn.bda.common.error.ProblemDetailBuilder;
import ar.edu.utn.bda.common.exception.RecursoNoEncontradoException;
import ar.edu.utn.bda.common.exception.ReglaNegocioVioladaException;
import ar.edu.utn.bda.common.exception.ServicioExternoNoDisponibleException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errores = new HashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errores.put(fe.getField(), fe.getDefaultMessage());
        }

        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.BAD_REQUEST,
                "validacion",
                "Error de Validación de Entrada",
                "Los datos enviados en la solicitud contienen errores de formato o valores no permitidos.",
                request.getRequestURI(),
                "VALIDACION_CAMPOS",
                MDC.get("correlationId"));

        pd.setProperty("errores", errores);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }

    @ExceptionHandler(SolicitudInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleSolicitudInvalida(SolicitudInvalidaException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.BAD_REQUEST,
                ex.getTipo(),
                "Solicitud Inválida",
                ex.getMessage(),
                request.getRequestURI(),
                ex.getCodigo(),
                MDC.get("correlationId"));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.FORBIDDEN,
                "acceso-denegado",
                "Acceso Denegado por Regla de Autorización",
                "El token es válido pero no posee el rol requerido para este recurso.",
                request.getRequestURI(),
                "ACCESO_DENEGADO",
                MDC.get("correlationId"));

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }
    @ExceptionHandler(AccesoProhibidoException.class)
    public ResponseEntity<ProblemDetail> handleAccesoProhibido(AccesoProhibidoException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.FORBIDDEN,
                "acceso-denegado",
                "Acceso Denegado por Regla de Autorización",
                ex.getMessage(),
                request.getRequestURI(),
                ex.getCodigo(),
                MDC.get("correlationId"));

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ProblemDetail> handleRecursoNoEncontrado(RecursoNoEncontradoException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.NOT_FOUND,
                "recurso-no-encontrado",
                "Recurso No Encontrado",
                ex.getMessage(),
                request.getRequestURI(),
                "RECURSO_NO_ENCONTRADO",
                MDC.get("correlationId"));

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }

    @ExceptionHandler(ReglaNegocioVioladaException.class)
    public ResponseEntity<ProblemDetail> handleReglaNegocio(ReglaNegocioVioladaException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.CONFLICT,
                "regla-negocio",
                "Conflicto de Regla de Negocio",
                ex.getMessage(),
                request.getRequestURI(),
                ex.getCodigo(),
                MDC.get("correlationId"));

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }

    @ExceptionHandler(ServicioExternoNoDisponibleException.class)
    public ResponseEntity<ProblemDetail> handleServicioExterno(ServicioExternoNoDisponibleException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.SERVICE_UNAVAILABLE,
                "servicio-no-disponible",
                "Servicio No Disponible",
                ex.getMessage(),
                request.getRequestURI(),
                ex.getCodigo(),
                MDC.get("correlationId"));

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleGeneral(Exception ex, HttpServletRequest request) {
        log.error("Error no controlado en ms-atencion: ", ex);
        ProblemDetail pd = ProblemDetailBuilder.build(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "error-interno",
                "Error Interno del Servidor",
                "Ocurrió un error inesperado al procesar la solicitud.",
                request.getRequestURI(),
                "ERROR_INESPERADO",
                MDC.get("correlationId"));

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }
}
