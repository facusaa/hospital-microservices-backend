package ar.edu.utn.bda.farmacia.exceptions;

import ar.edu.utn.bda.farmacia.config.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.time.Instant;
import java.util.stream.Collectors;

/** Traduce excepciones a ProblemDetail (RFC 7807, application/problem+json). */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String BASE = "https://hospital.bda.utn.edu.ar/errores/";

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ResponseEntity<ProblemDetail> noEncontrado(RecursoNoEncontradoException e, HttpServletRequest r) {
        return build(HttpStatus.NOT_FOUND, "Recurso No Encontrado", "recurso-no-encontrado", e.getMessage(), r);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ResponseEntity<ProblemDetail> regla(ReglaNegocioException e, HttpServletRequest r) {
        return build(HttpStatus.CONFLICT, "Conflicto de Regla de Negocio", "regla-negocio", e.getMessage(), r);
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    ResponseEntity<ProblemDetail> noDisponible(ServicioNoDisponibleException e, HttpServletRequest r) {
        log.warn("Servicio requerido no disponible: {}", e.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Servicio No Disponible", "servicio-no-disponible",
                e.getMessage(), r);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validacion(MethodArgumentNotValidException e, HttpServletRequest r) {
        String detalle = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, "Solicitud Inválida", "validacion", detalle, r);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ProblemDetail> constraint(ConstraintViolationException e, HttpServletRequest r) {
        return build(HttpStatus.BAD_REQUEST, "Solicitud Inválida", "validacion", e.getMessage(), r);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ProblemDetail> formato(Exception e, HttpServletRequest r) {
        return build(HttpStatus.BAD_REQUEST, "Solicitud Inválida", "formato",
                "El cuerpo o los parámetros de la solicitud tienen un formato inválido.", r);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> integridad(DataIntegrityViolationException e, HttpServletRequest r) {
        log.warn("Violación de integridad: {}", e.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "Conflicto de Integridad", "regla-negocio",
                "La operación viola una restricción de integridad de datos.", r);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> recurso(NoResourceFoundException e, HttpServletRequest r) {
        return build(HttpStatus.NOT_FOUND, "Recurso No Encontrado", "recurso-no-encontrado", "Ruta inexistente.", r);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> generico(Exception e, HttpServletRequest r) {
        log.error("Error no controlado", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error Interno", "error-interno",
                "Ocurrió un error inesperado.", r);
    }

    private ResponseEntity<ProblemDetail> build(HttpStatus status, String title, String slug, String detail,
                                                HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(BASE + slug));
        pd.setTitle(title);
        pd.setInstance(URI.create(req.getRequestURI()));
        pd.setProperty("timestamp", Instant.now().toString());
        pd.setProperty("correlationId", MDC.get(CorrelationIdFilter.MDC_KEY));
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(pd);
    }
}
