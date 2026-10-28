package ar.edu.utn.bda.common.dto;

import ar.edu.utn.bda.common.enums.EstadoPrescripcion;
import ar.edu.utn.bda.common.enums.EstadoValidacionFarmacia;

import java.time.LocalDateTime;

/** Resultado de un cambio (o intento repetido) de estado de una prescripcion. */
public record EstadoPrescripcionActualizadoDTO(
        Long prescripcionId,
        EstadoPrescripcion estado,
        EstadoValidacionFarmacia validacionFarmacia,
        Long dispensacionId,
        LocalDateTime fechaActualizacion) {
}
