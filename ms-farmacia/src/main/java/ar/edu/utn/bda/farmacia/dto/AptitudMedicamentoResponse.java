package ar.edu.utn.bda.farmacia.dto;

/** Contrato de GET /medicamentos/{codigo}/aptitud (equivale a AptitudMedicamentoDTO de hospital-common). */
public record AptitudMedicamentoResponse(String medicamentoCodigo, boolean apto, boolean alertaActiva, String motivo) {
}
