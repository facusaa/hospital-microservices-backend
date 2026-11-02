package ar.edu.utn.bda.farmacia.dto;

import ar.edu.utn.bda.farmacia.models.AuditoriaFarmacia;
import ar.edu.utn.bda.farmacia.models.TipoOperacion;

import java.time.LocalDateTime;

public record AuditoriaResponse(Long id, LocalDateTime fechaHora, TipoOperacion tipoOperacion, Long medicamentoId,
                                String resultado, String detalle, String correlationId) {
    public static AuditoriaResponse from(AuditoriaFarmacia a) {
        return new AuditoriaResponse(a.getId(), a.getFechaHora(), a.getTipoOperacion(), a.getMedicamentoId(),
                a.getResultado(), a.getDetalle(), a.getCorrelationId());
    }
}
