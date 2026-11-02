package ar.edu.utn.bda.farmacia.controllers;

import ar.edu.utn.bda.farmacia.services.AuditoriaService;
import ar.edu.utn.bda.farmacia.dto.AuditoriaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/farmacia/auditoria")
@Tag(name = "AuditorÃ­a")
public class AuditoriaController {
    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    @Operation(summary = "AuditorÃ­a de integraciones y eventos sanitarios (paginada, mÃ¡s recientes primero)")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FARMACEUTICO')")
    public Page<AuditoriaResponse> listar(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "50") int size) {
        return service.listar(page, size);
    }
}
