package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.models.AlertaMedicamento;
import ar.edu.utn.bda.farmacia.models.EstadoRevisionFda;
import ar.edu.utn.bda.farmacia.models.Medicamento;
import ar.edu.utn.bda.farmacia.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.farmacia.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.bda.farmacia.repositories.AlertaMedicamentoRepository;
import ar.edu.utn.bda.farmacia.repositories.MedicamentoRepository;
import ar.edu.utn.bda.farmacia.dto.AptitudMedicamentoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** EvaluaciÃ³n de aptitud sanitaria SOLO sobre datos locales: no consulta stock ni OpenFDA. */
@Service
public class AptitudService {
    private final MedicamentoRepository medicamentos;
    private final AlertaMedicamentoRepository alertas;

    public AptitudService(MedicamentoRepository medicamentos, AlertaMedicamentoRepository alertas) {
        this.medicamentos = medicamentos;
        this.alertas = alertas;
    }

    @Transactional(readOnly = true)
    public AptitudMedicamentoResponse evaluar(String codigo) {
        Medicamento m = medicamentos.findByCodigoCatalogo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El cÃ³digo de medicamento " + codigo + " no existe en el catÃ¡logo hospitalario"));

        if (m.getEstadoRevisionFda() == EstadoRevisionFda.PENDIENTE_INICIAL) {
            throw new ServicioNoDisponibleException("El medicamento " + codigo
                    + " aÃºn no tiene una verificaciÃ³n sanitaria inicial contra OpenFDA");
        }
        List<AlertaMedicamento> activas = alertas.findByMedicamentoIdAndActivaTrue(m.getId());
        if (m.getEstadoRevisionFda() == EstadoRevisionFda.CON_ALERTA_ACTIVA || !activas.isEmpty()) {
            String recall = activas.isEmpty() ? "N/D" : activas.get(0).getRecallNumber();
            return new AptitudMedicamentoResponse(codigo, false, true,
                    "Alerta sanitaria activa (Recall ID: " + recall + ")");
        }
        return new AptitudMedicamentoResponse(codigo, true, false, null);
    }
}
