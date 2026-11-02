package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.dto.DispensacionResponse;

/** repetida=true cuando la solicitud ya habÃ­a sido procesada (idempotencia por solicitudId). */
public record ResultadoDispensacion(DispensacionResponse comprobante, boolean repetida) {
}
