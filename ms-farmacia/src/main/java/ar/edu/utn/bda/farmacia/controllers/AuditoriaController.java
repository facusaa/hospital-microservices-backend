package ar.edu.utn.bda.farmacia.controllers;

import ar.edu.utn.bda.farmacia.dto.AuditoriaResponse;
import ar.edu.utn.bda.farmacia.services.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/farmacia/auditoria")
@Tag(name = "Auditoría")
public class AuditoriaController {
    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    @Operation(summary = "Auditoría de integraciones y eventos sanitarios (paginada, más recientes primero)")
    @GetMapping
    public Page<AuditoriaResponse> listar(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "50") int size) {
        return service.listar(page, size);
    }
}
