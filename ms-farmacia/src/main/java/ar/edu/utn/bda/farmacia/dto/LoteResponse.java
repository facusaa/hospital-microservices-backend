package ar.edu.utn.bda.farmacia.dto;

import ar.edu.utn.bda.farmacia.models.EstadoLote;
import ar.edu.utn.bda.farmacia.models.LoteStock;

import java.time.LocalDate;

public record LoteResponse(Long id, String medicamentoCodigo, String numeroLote, LocalDate fechaVencimiento,
                           Integer cantidadInicial, Integer cantidadDisponible, EstadoLote estado, String motivoBloqueo) {
    public static LoteResponse from(LoteStock l) {
        return new LoteResponse(l.getId(), l.getMedicamento().getCodigoCatalogo(), l.getNumeroLote(),
                l.getFechaVencimiento(), l.getCantidadInicial(), l.getCantidadDisponible(), l.getEstado(),
                l.getMotivoBloqueo());
    }
}
