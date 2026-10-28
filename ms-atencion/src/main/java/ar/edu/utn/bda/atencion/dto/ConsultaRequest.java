package ar.edu.utn.bda.atencion.dto;

import jakarta.validation.constraints.NotNull;

public record ConsultaRequest(
        @NotNull(message = "El ID del turno es obligatorio")
        Long turnoId,
        String diagnosticoObservaciones) {
}
