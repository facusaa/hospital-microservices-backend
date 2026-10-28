package ar.edu.utn.bda.atencion.dto;

import ar.edu.utn.bda.atencion.models.Prescripcion;
import ar.edu.utn.bda.common.enums.EstadoPrescripcion;
import ar.edu.utn.bda.common.enums.EstadoValidacionFarmacia;

import java.time.LocalDateTime;

public record PrescripcionResponse(
        Long prescripcionId,
        Long consultaId,
        Long pacienteId,
        Long profesionalId,
        String medicamentoCodigo,
        Integer cantidadIndicada,
        Integer duracionDias,
        String posologia,
        LocalDateTime fechaEmision,
        EstadoPrescripcion estado,
        EstadoValidacionFarmacia validacionFarmacia,
        Long dispensacionId,
        String advertencia) {

    public static PrescripcionResponse from(Prescripcion p, String advertencia) {
        return new PrescripcionResponse(
                p.getId(),
                p.getConsulta().getId(),
                p.getConsulta().getTurno().getPaciente().getId(),
                p.getConsulta().getTurno().getProfesional().getId(),
                p.getMedicamentoCodigo(),
                p.getCantidadIndicada(),
                p.getDuracionDias(),
                p.getPosologia(),
                p.getFechaEmision(),
                p.getEstado(),
                p.getValidacionFarmacia(),
                p.getDispensacionIdRemota(),
                advertencia);
    }
}
