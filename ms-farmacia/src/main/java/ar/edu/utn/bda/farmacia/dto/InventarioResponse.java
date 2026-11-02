package ar.edu.utn.bda.farmacia.dto;

import ar.edu.utn.bda.farmacia.models.EstadoRevisionFda;

import java.util.List;

public record InventarioResponse(String medicamentoCodigo, String medicamentoNombre,
                                 EstadoRevisionFda estadoRevisionFda, int stockDispensable, List<LoteResponse> lotes) {
}
