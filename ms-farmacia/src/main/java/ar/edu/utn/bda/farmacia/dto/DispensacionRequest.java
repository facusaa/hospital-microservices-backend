package ar.edu.utn.bda.farmacia.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record DispensacionRequest(
        @NotNull UUID solicitudId,
        @NotNull @Positive Long prescripcionId,
        @Size(max = 50) String farmaceuticoMatricula) {
}
