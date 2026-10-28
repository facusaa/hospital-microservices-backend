package ar.edu.utn.bda.common.dto;

import ar.edu.utn.bda.common.enums.EstadoPrescripcion;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Cuerpo de {@code PATCH /api/atencion/prescripciones/{id}/estado}, emitido por ms-farmacia.
 * {@code nuevoEstado} solo puede ser DISPENSADA o ANULADA; dispensacionId es obligatorio para DISPENSADA.
 */
public record ActualizarEstadoPrescripcionRequest(
        @NotNull EstadoPrescripcion nuevoEstado,
        @NotNull UUID solicitudId,
        Long dispensacionId,
        String motivo) {
}
