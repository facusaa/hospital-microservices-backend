package ar.edu.utn.bda.farmacia.dto;

import ar.edu.utn.bda.farmacia.models.AlcanceAlerta;
import ar.edu.utn.bda.farmacia.models.AlertaMedicamento;

import java.time.LocalDateTime;

public record AlertaResponse(String recallNumber, String clasificacion, String estadoFda, String motivoRetiro,
                             AlcanceAlerta alcance, boolean activa, LocalDateTime fechaDeteccion) {
    public static AlertaResponse from(AlertaMedicamento a) {
        return new AlertaResponse(a.getRecallNumber(), a.getClasificacion(), a.getEstadoFda(), a.getMotivoRetiro(),
                a.getAlcance(), a.isActiva(), a.getFechaDeteccion());
    }
}
