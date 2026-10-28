package ar.edu.utn.bda.atencion.controllers;

import ar.edu.utn.bda.atencion.dto.CambioEstadoTurnoRequest;
import ar.edu.utn.bda.atencion.dto.TurnoRequest;
import ar.edu.utn.bda.atencion.dto.TurnoResponse;
import ar.edu.utn.bda.atencion.services.TurnoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/atencion/turnos")
@Tag(name = "Turnos", description = "Agenda de turnos médicos y prevención de superposiciones")
@SecurityRequirement(name = "bearerAuth")
public class TurnoController {

    private final TurnoService turnoService;

    public TurnoController(TurnoService turnoService) {
        this.turnoService = turnoService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OPERADOR', 'ADMIN')")
    @Operation(summary = "Programa un turno validando que el profesional esté habilitado y sin solapamiento temporal")
    public ResponseEntity<TurnoResponse> programarTurno(@Valid @RequestBody TurnoRequest req) {
        TurnoResponse res = turnoService.programarTurno(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERADOR', 'PROFESIONAL', 'ADMIN')")
    @Operation(summary = "Obtiene los datos de un turno por su ID")
    public ResponseEntity<TurnoResponse> obtenerPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(turnoService.obtenerPorId(id));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('OPERADOR', 'PROFESIONAL', 'ADMIN')")
    @Operation(summary = "Permite cancelar un turno en estado PROGRAMADO")
    public ResponseEntity<TurnoResponse> cambiarEstado(@PathVariable("id") Long id,
                                                      @Valid @RequestBody CambioEstadoTurnoRequest req) {
        TurnoResponse res = turnoService.cambiarEstado(id, req);
        return ResponseEntity.ok(res);
    }
}
