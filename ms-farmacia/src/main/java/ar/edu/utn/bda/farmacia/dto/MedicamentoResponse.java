package ar.edu.utn.bda.farmacia.dto;

import ar.edu.utn.bda.farmacia.models.EstadoRevisionFda;
import ar.edu.utn.bda.farmacia.models.Medicamento;

import java.time.LocalDateTime;

public record MedicamentoResponse(Long id, String codigoCatalogo, String nombreComercial, String principioActivo,
                                  String terminoBusquedaFda, String ndcReferencia, String presentacion,
                                  EstadoRevisionFda estadoRevisionFda, LocalDateTime fechaUltimaConsultaFda,
                                  String advertencia) {
    public static MedicamentoResponse from(Medicamento m, String advertencia) {
        return new MedicamentoResponse(m.getId(), m.getCodigoCatalogo(), m.getNombreComercial(), m.getPrincipioActivo(),
                m.getTerminoBusquedaFda(), m.getNdcReferencia(), m.getPresentacion(), m.getEstadoRevisionFda(),
                m.getFechaUltimaConsultaFda(), advertencia);
    }
}
