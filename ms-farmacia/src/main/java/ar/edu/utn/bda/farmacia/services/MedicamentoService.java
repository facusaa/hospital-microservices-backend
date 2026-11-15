package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.models.Medicamento;
import ar.edu.utn.bda.farmacia.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.farmacia.exceptions.ReglaNegocioException;
import ar.edu.utn.bda.farmacia.repositories.AlertaMedicamentoRepository;
import ar.edu.utn.bda.farmacia.repositories.MedicamentoRepository;
import ar.edu.utn.bda.farmacia.dto.AlertaResponse;
import ar.edu.utn.bda.farmacia.dto.MedicamentoRequest;
import ar.edu.utn.bda.farmacia.dto.MedicamentoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MedicamentoService {
    private final MedicamentoRepository medicamentos;
    private final AlertaMedicamentoRepository alertas;
    private final AlertaService alertaService;

    public MedicamentoService(MedicamentoRepository medicamentos, AlertaMedicamentoRepository alertas,
                              AlertaService alertaService) {
        this.medicamentos = medicamentos;
        this.alertas = alertas;
        this.alertaService = alertaService;
    }

    /** Alta (nace PENDIENTE_INICIAL) + consulta inicial a OpenFDA. La falla de OpenFDA no impide el alta. */
    public MedicamentoResponse crear(MedicamentoRequest req) {
        if (medicamentos.existsByCodigoCatalogo(req.codigoCatalogo())) {
            throw new ReglaNegocioException("Ya existe un medicamento con cÃ³digo " + req.codigoCatalogo());
        }
        Medicamento m = new Medicamento();
        m.setCodigoCatalogo(req.codigoCatalogo().trim());
        m.setNombreComercial(req.nombreComercial().trim());
        m.setPrincipioActivo(req.principioActivo().trim());
        m.setTerminoBusquedaFda(req.terminoBusquedaFda().trim());
        m.setNdcReferencia(req.ndcReferencia());
        m.setPresentacion(req.presentacion().trim());
        m = medicamentos.save(m);

        ResultadoSincronizacion r = alertaService.sincronizar(m);
        Medicamento actualizado = medicamentos.findById(m.getId()).orElse(m);
        String advertencia = r.exito() ? null
                : "OpenFDA no disponible: el medicamento queda en " + actualizado.getEstadoRevisionFda()
                + " y no podrÃ¡ prescribirse/dispensarse hasta una consulta exitosa (POST /medicamentos/{id}/alertas).";
        return MedicamentoResponse.from(actualizado, advertencia);
    }

    @Transactional(readOnly = true)
    public List<MedicamentoResponse> listar() {
        return medicamentos.findAll().stream().map(m -> MedicamentoResponse.from(m, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<AlertaResponse> alertasDe(Long medicamentoId) {
        if (!medicamentos.existsById(medicamentoId)) {
            throw new RecursoNoEncontradoException("Medicamento " + medicamentoId + " inexistente");
        }
        return alertas.findByMedicamentoId(medicamentoId).stream().map(AlertaResponse::from).toList();
    }
}
