package ar.edu.utn.bda.atencion.dto;

import ar.edu.utn.bda.atencion.models.EstadoTurno;
import jakarta.validation.constraints.NotNull;

public record CambioEstadoTurnoRequest(
        @NotNull(message = "El nuevo estado es obligatorio")
        EstadoTurno nuevoEstado) {
}
