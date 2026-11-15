package ar.edu.utn.bda.farmacia.controllers;

import ar.edu.utn.bda.farmacia.dto.InventarioResponse;
import ar.edu.utn.bda.farmacia.dto.LoteRequest;
import ar.edu.utn.bda.farmacia.dto.LoteResponse;
import ar.edu.utn.bda.farmacia.services.LoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/farmacia")
@Tag(name = "Lotes e inventario")
public class LoteController {
    private final LoteService lotes;

    public LoteController(LoteService lotes) {
        this.lotes = lotes;
    }

    @Operation(summary = "Ingreso de lote (BLOQUEADO si el medicamento tiene alerta activa)")
    @PostMapping("/lotes")
    public ResponseEntity<LoteResponse> registrar(@Valid @RequestBody LoteRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lotes.registrar(req));
    }

    @Operation(summary = "Inventario por medicamento y estado de lotes")
    @GetMapping("/inventario")
    public List<InventarioResponse> inventario() {
        return lotes.inventario();
    }
}
