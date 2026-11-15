package ar.edu.utn.bda.farmacia.controllers;

import ar.edu.utn.bda.common.http.HttpHeadersConstants;
import ar.edu.utn.bda.farmacia.dto.DispensacionRequest;
import ar.edu.utn.bda.farmacia.dto.DispensacionResponse;
import ar.edu.utn.bda.farmacia.services.DispensacionService;
import ar.edu.utn.bda.farmacia.services.ResultadoDispensacion;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/farmacia/dispensaciones")
@Tag(name = "Dispensaciones")
public class DispensacionController {
    private final DispensacionService service;

    public DispensacionController(DispensacionService service) {
        this.service = service;
    }

    @Operation(summary = "Dispensación controlada (FEFO, idempotente por solicitudId). 201 nueva / 200 repetida")
    @PostMapping
    public ResponseEntity<DispensacionResponse> dispensar(
            @Valid @RequestBody DispensacionRequest req,
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeadersConstants.AUTHENTICATED_USER, required = false) String usuarioAutenticado) {
        String usuario = req.farmaceuticoMatricula() != null && !req.farmaceuticoMatricula().isBlank()
                ? req.farmaceuticoMatricula()
                : (usuarioAutenticado != null && !usuarioAutenticado.isBlank()
                        ? usuarioAutenticado : "desconocido");
        ResultadoDispensacion r = service.dispensar(req, usuario);
        return ResponseEntity.status(r.repetida() ? HttpStatus.OK : HttpStatus.CREATED).body(r.comprobante());
    }

    @Operation(summary = "Comprobante de dispensación con desglose de lotes")
    @GetMapping("/{id}")
    public DispensacionResponse obtener(@PathVariable("id") Long id) {
        return service.obtener(id);
    }
}
