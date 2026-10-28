package ar.edu.utn.bda.atencion.dto;

import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Turno;

import java.time.LocalDateTime;

public record TurnoResponse(
        Long turnoId,
        Long pacienteId,
        Long profesionalId,
        LocalDateTime fechaHoraInicio,
        LocalDateTime fechaHoraFin,
        int duracionMinutos,
        EstadoTurno estado) {

    public static TurnoResponse from(Turno t) {
        return new TurnoResponse(
                t.getId(),
                t.getPaciente().getId(),
                t.getProfesional().getId(),
                t.getFechaHoraInicio(),
                t.getFechaHoraFin(),
                t.getDuracionMinutos(),
                t.getEstado());
    }
}
