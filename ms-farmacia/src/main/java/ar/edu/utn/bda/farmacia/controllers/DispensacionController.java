package ar.edu.utn.bda.farmacia.controllers;

import ar.edu.utn.bda.farmacia.services.DispensacionService;
import ar.edu.utn.bda.farmacia.services.ResultadoDispensacion;
import ar.edu.utn.bda.farmacia.dto.DispensacionRequest;
import ar.edu.utn.bda.farmacia.dto.DispensacionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/farmacia/dispensaciones")
@Tag(name = "Dispensaciones")
public class DispensacionController {
    private final DispensacionService service;

    public DispensacionController(DispensacionService service) {
        this.service = service;
    }

    @Operation(summary = "DispensaciÃ³n controlada (FEFO, idempotente por solicitudId). 201 nueva / 200 repetida")
    @PostMapping
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public ResponseEntity<DispensacionResponse> dispensar(@Valid @RequestBody DispensacionRequest req,
                                                          @AuthenticationPrincipal Jwt jwt) {
        String usuario = req.farmaceuticoMatricula() != null && !req.farmaceuticoMatricula().isBlank()
                ? req.farmaceuticoMatricula()
                : (jwt != null && jwt.getClaimAsString("preferred_username") != null
                        ? jwt.getClaimAsString("preferred_username") : "desconocido");
        ResultadoDispensacion r = service.dispensar(req, usuario);
        return ResponseEntity.status(r.repetida() ? HttpStatus.OK : HttpStatus.CREATED).body(r.comprobante());
    }

    @Operation(summary = "Comprobante de dispensaciÃ³n con desglose de lotes")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('FARMACEUTICO','ADMIN')")
    public DispensacionResponse obtener(@PathVariable("id") Long id) {
        return service.obtener(id);
    }
}
