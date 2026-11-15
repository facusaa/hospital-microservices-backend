package ar.edu.utn.bda.farmacia.controllers;

import ar.edu.utn.bda.farmacia.dto.AlertaResponse;
import ar.edu.utn.bda.farmacia.dto.AptitudMedicamentoResponse;
import ar.edu.utn.bda.farmacia.dto.MedicamentoRequest;
import ar.edu.utn.bda.farmacia.dto.MedicamentoResponse;
import ar.edu.utn.bda.farmacia.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.bda.farmacia.services.AlertaService;
import ar.edu.utn.bda.farmacia.services.AptitudService;
import ar.edu.utn.bda.farmacia.services.MedicamentoService;
import ar.edu.utn.bda.farmacia.services.ResultadoSincronizacion;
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

import java.util.List;

@RestController
@RequestMapping("/api/farmacia/medicamentos")
@Tag(name = "Medicamentos y alertas")
public class MedicamentoController {
    private final MedicamentoService medicamentos;
    private final AptitudService aptitud;
    private final AlertaService alertas;

    public MedicamentoController(MedicamentoService medicamentos, AptitudService aptitud, AlertaService alertas) {
        this.medicamentos = medicamentos;
        this.aptitud = aptitud;
        this.alertas = alertas;
    }

    @Operation(summary = "Alta de medicamento en el catálogo e intento de consulta inicial a OpenFDA")
    @PostMapping
    public ResponseEntity<MedicamentoResponse> crear(@Valid @RequestBody MedicamentoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medicamentos.crear(req));
    }

    @Operation(summary = "Listado del catálogo")
    @GetMapping
    public List<MedicamentoResponse> listar() {
        return medicamentos.listar();
    }

    @Operation(summary = "Aptitud sanitaria (solo lectura, no consulta stock)")
    @GetMapping("/{codigo}/aptitud")
    public AptitudMedicamentoResponse aptitud(@PathVariable("codigo") String codigo) {
        return aptitud.evaluar(codigo);
    }

    @Operation(summary = "Fuerza la sincronización con OpenFDA (503 si OpenFDA no responde)")
    @PostMapping("/{id}/alertas")
    public ResultadoSincronizacion sincronizar(@PathVariable("id") Long id) {
        ResultadoSincronizacion r = alertas.sincronizar(id);
        if (!r.exito()) {
            throw new ServicioNoDisponibleException("OpenFDA no disponible: " + r.detalle()
                    + ". Estado del medicamento: " + r.estadoRevisionFda());
        }
        return r;
    }

    @Operation(summary = "Alertas registradas para un medicamento")
    @GetMapping("/{id}/alertas")
    public List<AlertaResponse> alertas(@PathVariable("id") Long id) {
        return medicamentos.alertasDe(id);
    }
}
