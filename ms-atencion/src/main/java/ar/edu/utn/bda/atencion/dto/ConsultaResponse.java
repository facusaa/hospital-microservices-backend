package ar.edu.utn.bda.atencion.dto;

import ar.edu.utn.bda.atencion.models.Consulta;
import ar.edu.utn.bda.atencion.models.EstadoTurno;

import java.time.LocalDateTime;

public record ConsultaResponse(
        Long consultaId,
        Long turnoId,
        Long pacienteId,
        Long profesionalId,
        LocalDateTime fechaHora,
        String diagnosticoObservaciones,
        EstadoTurno estadoTurnoActualizado) {

    public static ConsultaResponse from(Consulta c) {
        return new ConsultaResponse(
                c.getId(),
                c.getTurno().getId(),
                c.getTurno().getPaciente().getId(),
                c.getTurno().getProfesional().getId(),
                c.getFechaHora(),
                c.getDiagnosticoObservaciones(),
                c.getTurno().getEstado());
    }
}
