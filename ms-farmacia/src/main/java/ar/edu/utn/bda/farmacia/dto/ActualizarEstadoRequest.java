package ar.edu.utn.bda.farmacia.dto;

import java.util.UUID;

/** Cuerpo de PATCH /api/atencion/prescripciones/{id}/estado (ActualizarEstadoPrescripcionRequest). */
public record ActualizarEstadoRequest(String nuevoEstado, UUID solicitudId, Long dispensacionId, String motivo) {
}
