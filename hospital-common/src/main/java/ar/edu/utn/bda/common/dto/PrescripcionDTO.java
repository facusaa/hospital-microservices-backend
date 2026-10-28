package ar.edu.utn.bda.common.dto;

import ar.edu.utn.bda.common.enums.EstadoPrescripcion;
import ar.edu.utn.bda.common.enums.EstadoValidacionFarmacia;

/** Vista de una prescripcion que ms-atencion expone a ms-farmacia. */
public record PrescripcionDTO(
        Long prescripcionId,
        Long consultaId,
        Long pacienteId,
        Long profesionalId,
        String medicamentoCodigo,
        Integer cantidadIndicada,
        Integer duracionDias,
        EstadoPrescripcion estado,
        EstadoValidacionFarmacia validacionFarmacia) {
}
