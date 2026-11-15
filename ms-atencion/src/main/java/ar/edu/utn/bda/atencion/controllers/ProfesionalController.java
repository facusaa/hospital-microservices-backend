package ar.edu.utn.bda.atencion.controllers;

import ar.edu.utn.bda.atencion.dto.ProfesionalRequest;
import ar.edu.utn.bda.atencion.dto.ProfesionalResponse;
import ar.edu.utn.bda.atencion.services.ProfesionalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/atencion/profesionales")
@Tag(name = "Profesionales", description = "Gestión de profesionales médicos y habilitación")
public class ProfesionalController {

    private final ProfesionalService profesionalService;

    public ProfesionalController(ProfesionalService profesionalService) {
        this.profesionalService = profesionalService;
    }

    @PostMapping
    @Operation(summary = "Registra un profesional médico con matrícula única y habilitado")
    public ResponseEntity<ProfesionalResponse> registrarProfesional(@Valid @RequestBody ProfesionalRequest req) {
        ProfesionalResponse res = profesionalService.registrarProfesional(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene los datos de un profesional por su ID")
    public ResponseEntity<ProfesionalResponse> obtenerPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(profesionalService.obtenerPorId(id));
    }
}
