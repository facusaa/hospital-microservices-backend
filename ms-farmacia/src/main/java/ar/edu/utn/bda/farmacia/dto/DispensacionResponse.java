package ar.edu.utn.bda.farmacia.dto;

import ar.edu.utn.bda.farmacia.models.Dispensacion;
import ar.edu.utn.bda.farmacia.models.EstadoDispensacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record DispensacionResponse(Long dispensacionId, UUID solicitudId, Long prescripcionId, LocalDateTime fechaHora,
                                   String medicamentoCodigo, String medicamentoNombre, Integer cantidadTotalDispensada,
                                   String usuarioFarmacia, List<Detalle> detalles, EstadoDispensacion estado,
                                   String motivoRechazo) {

    public record Detalle(String loteNumero, LocalDate fechaVencimiento, Integer cantidadDescontada) {}

    public static DispensacionResponse from(Dispensacion d) {
        List<Detalle> det = d.getDetalles().stream()
                .map(x -> new Detalle(x.getLoteStock().getNumeroLote(), x.getLoteStock().getFechaVencimiento(),
                        x.getCantidadDescontada()))
                .toList();
        return new DispensacionResponse(d.getId(), d.getSolicitudId(), d.getPrescripcionId(), d.getFechaHora(),
                d.getMedicamento().getCodigoCatalogo(), d.getMedicamento().getNombreComercial(), d.getCantidadTotal(),
                d.getUsuarioFarmacia(), det, d.getEstado(), d.getMotivoRechazo());
    }
}
