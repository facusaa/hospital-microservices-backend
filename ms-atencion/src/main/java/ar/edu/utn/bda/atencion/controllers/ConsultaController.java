package ar.edu.utn.bda.atencion.controllers;

import ar.edu.utn.bda.atencion.dto.ConsultaRequest;
import ar.edu.utn.bda.atencion.dto.ConsultaResponse;
import ar.edu.utn.bda.atencion.services.ConsultaService;
import ar.edu.utn.bda.common.http.HttpHeadersConstants;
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
@RequestMapping("/api/atencion/consultas")
@Tag(name = "Consultas", description = "Atención médica efectiva y transición atómica del turno a ATENDIDO")
public class ConsultaController {

    private final ConsultaService consultaService;

    public ConsultaController(ConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    @PostMapping
    @Operation(summary = "Registra la consulta médica única para un turno PROGRAMADO y pasa el turno a ATENDIDO")
    public ResponseEntity<ConsultaResponse> registrarConsulta(
            @Valid @RequestBody ConsultaRequest req,
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeadersConstants.AUTHENTICATED_USER, required = false) String usuarioAutenticado) {
        ConsultaResponse res = consultaService.registrarConsulta(req, usuarioAutenticado);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene los datos de una consulta por su ID")
    public ResponseEntity<ConsultaResponse> obtenerPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(consultaService.obtenerPorId(id));
    }
}
