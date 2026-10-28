package ar.edu.utn.bda.atencion.dto;

import ar.edu.utn.bda.atencion.models.Profesional;

public record ProfesionalResponse(
        Long id,
        String matricula,
        String nombreCompleto,
        String especialidad,
        boolean habilitado) {

    public static ProfesionalResponse from(Profesional p) {
        return new ProfesionalResponse(p.getId(), p.getMatricula(), p.getNombreCompleto(),
                p.getEspecialidad(), p.isHabilitado());
    }
}
