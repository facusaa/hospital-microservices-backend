package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.models.EstadoRevisionFda;

public record ResultadoSincronizacion(String medicamentoCodigo, EstadoRevisionFda estadoRevisionFda, boolean exito,
                                      long alertasActivas, int lotesBloqueados, String detalle) {
}
