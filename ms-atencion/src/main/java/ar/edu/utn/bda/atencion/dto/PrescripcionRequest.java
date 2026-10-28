package ar.edu.utn.bda.atencion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PrescripcionRequest(
        @NotNull(message = "El ID de la consulta es obligatorio")
        Long consultaId,

        @NotBlank(message = "El código de medicamento es obligatorio")
        @Size(max = 50, message = "El código de medicamento no puede exceder 50 caracteres")
        String medicamentoCodigo,

        @NotNull(message = "La cantidad indicada es obligatoria")
        @Positive(message = "La cantidad indicada debe ser mayor a 0")
        Integer cantidadIndicada,

        @NotNull(message = "La duración en días es obligatoria")
        @Positive(message = "La duración en días debe ser mayor a 0")
        Integer duracionDias,

        @Size(max = 255, message = "La posología no puede exceder 255 caracteres")
        String posologia) {
}
