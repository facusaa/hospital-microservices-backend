package ar.edu.utn.bda.atencion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public record TurnoRequest(
        @NotNull(message = "El ID del paciente es obligatorio")
        Long pacienteId,

        @NotNull(message = "El ID del profesional es obligatorio")
        Long profesionalId,

        @NotNull(message = "La fecha y hora de inicio es obligatoria")
        LocalDateTime fechaHoraInicio,

        @Positive(message = "La duración en minutos debe ser mayor a 0")
        Integer duracionMinutos) {
}
