package ar.edu.utn.bda.atencion.dto;

import ar.edu.utn.bda.atencion.models.Paciente;

import java.time.LocalDate;

public record PacienteResponse(Long id, String dni, String nombreCompleto, LocalDate fechaNacimiento) {

    public static PacienteResponse from(Paciente p) {
        return new PacienteResponse(p.getId(), p.getDni(), p.getNombreCompleto(), p.getFechaNacimiento());
    }
}
