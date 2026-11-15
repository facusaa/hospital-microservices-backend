package ar.edu.utn.bda.atencion.controllers;

import ar.edu.utn.bda.atencion.dto.PrescripcionRequest;
import ar.edu.utn.bda.atencion.dto.PrescripcionResponse;
import ar.edu.utn.bda.atencion.services.PrescripcionService;
import ar.edu.utn.bda.common.dto.ActualizarEstadoPrescripcionRequest;
import ar.edu.utn.bda.common.dto.EstadoPrescripcionActualizadoDTO;
import ar.edu.utn.bda.common.http.HttpHeadersConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/atencion/prescripciones")
@Tag(name = "Prescripciones", description = "Ciclo de vida de prescripciones médicas y sincronización con Farmacia")
public class PrescripcionController {

    private final PrescripcionService prescripcionService;

    public PrescripcionController(PrescripcionService prescripcionService) {
        this.prescripcionService = prescripcionService;
    }

    @PostMapping
    @Operation(summary = "Emite una prescripción médica validando aptitud en ms-farmacia (o aplicando fallback a PENDIENTE)")
    public ResponseEntity<PrescripcionResponse> emitirPrescripcion(
            @Valid @RequestBody PrescripcionRequest req,
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeadersConstants.AUTHENTICATED_USER, required = false) String usuarioAutenticado) {
        PrescripcionResponse res = prescripcionService.emitirPrescripcion(req, usuarioAutenticado);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene los detalles completos de una prescripción por su ID")
    public ResponseEntity<PrescripcionResponse> obtenerPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(prescripcionService.obtenerPorId(id));
    }

    @PatchMapping("/{id}/anular")
    @Operation(summary = "Anula una prescripción médica que aún se encuentre en estado EMITIDA")
    public ResponseEntity<PrescripcionResponse> anularPrescripcion(
            @PathVariable("id") Long id,
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeadersConstants.AUTHENTICATED_USER, required = false) String usuarioAutenticado) {
        PrescripcionResponse res = prescripcionService.anularPrescripcion(id, usuarioAutenticado);
        return ResponseEntity.ok(res);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Endpoint técnico idempotente invocado por ms-farmacia para transicionar a DISPENSADA o ANULADA")
    public ResponseEntity<EstadoPrescripcionActualizadoDTO> actualizarEstado(
            @PathVariable("id") Long id,
            @Valid @RequestBody ActualizarEstadoPrescripcionRequest req) {
        EstadoPrescripcionActualizadoDTO res = prescripcionService.actualizarEstadoDesdeFarmacia(id, req);
        return ResponseEntity.ok(res);
    }
}
