package ar.edu.utn.bda.atencion.controllers;

import ar.edu.utn.bda.atencion.dto.PacienteRequest;
import ar.edu.utn.bda.atencion.dto.PacienteResponse;
import ar.edu.utn.bda.atencion.services.PacienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/atencion/pacientes")
@Tag(name = "Pacientes", description = "Gestión de datos filiatorios de pacientes")
@SecurityRequirement(name = "bearerAuth")
public class PacienteController {

    private final PacienteService pacienteService;

    public PacienteController(PacienteService pacienteService) {
        this.pacienteService = pacienteService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OPERADOR', 'ADMIN')")
    @Operation(summary = "Registra un nuevo paciente validando unicidad de DNI")
    public ResponseEntity<PacienteResponse> registrarPaciente(@Valid @RequestBody PacienteRequest req) {
        PacienteResponse res = pacienteService.registrarPaciente(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERADOR', 'PROFESIONAL', 'ADMIN')")
    @Operation(summary = "Obtiene los datos de un paciente por su ID")
    public ResponseEntity<PacienteResponse> obtenerPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(pacienteService.obtenerPorId(id));
    }
}
