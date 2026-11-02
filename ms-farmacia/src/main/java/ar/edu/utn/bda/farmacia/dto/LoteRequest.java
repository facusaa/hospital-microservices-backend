package ar.edu.utn.bda.farmacia.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record LoteRequest(
        @NotBlank @Size(max = 50) String medicamentoCodigo,
        @NotBlank @Size(max = 50) String numeroLote,
        @NotNull @Future LocalDate fechaVencimiento,
        @NotNull @Positive Integer cantidadInicial) {
}
