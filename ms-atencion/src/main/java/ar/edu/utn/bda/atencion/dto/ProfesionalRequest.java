package ar.edu.utn.bda.atencion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfesionalRequest(
        @NotBlank(message = "La matrícula es obligatoria")
        @Size(max = 30, message = "La matrícula no puede exceder 30 caracteres")
        String matricula,

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 150, message = "El nombre completo no puede exceder 150 caracteres")
        String nombreCompleto,

        @NotBlank(message = "La especialidad es obligatoria")
        @Size(max = 100, message = "La especialidad no puede exceder 100 caracteres")
        String especialidad) {
}
