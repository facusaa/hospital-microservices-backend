package ar.edu.utn.bda.farmacia.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Contrato de GET /api/atencion/prescripciones/{id} (equivale a PrescripcionDTO de hospital-common).
 * Si el equipo prefiere, puede reemplazarse por el DTO comÃºn sin cambiar el resto del cÃ³digo.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PrescripcionRemota(Long prescripcionId, Long consultaId, Long pacienteId, Long profesionalId,
                                 String medicamentoCodigo, Integer cantidadIndicada, Integer duracionDias,
                                 String estado, String validacionFarmacia) {
}
