package ar.edu.utn.bda.farmacia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MedicamentoRequest(
        @NotBlank @Size(max = 50) String codigoCatalogo,
        @NotBlank @Size(max = 120) String nombreComercial,
        @NotBlank @Size(max = 120) String principioActivo,
        @NotBlank @Size(max = 120) String terminoBusquedaFda,
        @Size(max = 50) String ndcReferencia,
        @NotBlank @Size(max = 100) String presentacion) {
}
