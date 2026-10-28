package ar.edu.utn.bda.common.dto;

/** Respuesta de {@code GET /api/farmacia/medicamentos/{codigo}/aptitud}. */
public record AptitudMedicamentoDTO(
        String medicamentoCodigo,
        boolean apto,
        boolean alertaActiva,
        String motivo) {
}
