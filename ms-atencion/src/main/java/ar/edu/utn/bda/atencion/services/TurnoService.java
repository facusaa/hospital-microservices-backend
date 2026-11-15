package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.CambioEstadoTurnoRequest;
import ar.edu.utn.bda.atencion.dto.TurnoRequest;
import ar.edu.utn.bda.atencion.dto.TurnoResponse;
import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Paciente;
import ar.edu.utn.bda.atencion.models.Profesional;
import ar.edu.utn.bda.atencion.models.Turno;
import ar.edu.utn.bda.atencion.repositories.PacienteRepository;
import ar.edu.utn.bda.atencion.repositories.ProfesionalRepository;
import ar.edu.utn.bda.atencion.repositories.TurnoRepository;
import ar.edu.utn.bda.atencion.exceptions.AccesoProhibidoException;
import ar.edu.utn.bda.atencion.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.atencion.exceptions.ReglaNegocioVioladaException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class TurnoService {

    private final TurnoRepository turnoRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;

    public TurnoService(TurnoRepository turnoRepository,
                        PacienteRepository pacienteRepository,
                        ProfesionalRepository profesionalRepository) {
        this.turnoRepository = turnoRepository;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
    }

    @Transactional
    public TurnoResponse programarTurno(TurnoRequest req) {
        Paciente paciente = pacienteRepository.findById(req.pacienteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el paciente con ID " + req.pacienteId()));

        Profesional profesional = profesionalRepository.findByIdForUpdate(req.profesionalId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el profesional con ID " + req.profesionalId()));

        if (!profesional.isHabilitado()) {
            throw new AccesoProhibidoException(
                    "PROFESIONAL_NO_HABILITADO",
                    "El profesional no se encuentra habilitado para recibir turnos.");
        }

        int duracion = req.duracionMinutos() != null ? req.duracionMinutos() : 30;
        LocalDateTime fin = req.fechaHoraInicio().plusMinutes(duracion);

        boolean superpuesto = turnoRepository.existeSuperposicion(
                profesional.getId(),
                req.fechaHoraInicio(),
                fin,
                EstadoTurno.CANCELADO);

        if (superpuesto) {
            throw new ReglaNegocioVioladaException(
                    "TURNO_SUPERPUESTO",
                    "El profesional ya posee un turno programado o atendido en el intervalo seleccionado.");
        }

        Turno nuevoTurno = Turno.programar(paciente, profesional, req.fechaHoraInicio(), duracion);
        Turno guardado = turnoRepository.save(nuevoTurno);
        return TurnoResponse.from(guardado);
    }

    @Transactional
    public TurnoResponse cambiarEstado(Long id, CambioEstadoTurnoRequest req) {
        Turno turno = turnoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el turno con ID " + id));

        if (req.nuevoEstado() != EstadoTurno.CANCELADO) {
            throw new ReglaNegocioVioladaException(
                    "TRANSICION_INVALIDA",
                    "Solo se permite la cancelación manual hacia estado CANCELADO.");
        }

        if (turno.getEstado() != EstadoTurno.PROGRAMADO) {
            throw new ReglaNegocioVioladaException(
                    "TRANSICION_INVALIDA",
                    "Solo un turno en estado PROGRAMADO puede pasar a CANCELADO. El estado actual es " + turno.getEstado());
        }

        turno.setEstado(EstadoTurno.CANCELADO);
        Turno actualizado = turnoRepository.save(turno);
        return TurnoResponse.from(actualizado);
    }

    @Transactional(readOnly = true)
    public TurnoResponse obtenerPorId(Long id) {
        Turno turno = turnoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el turno con ID " + id));
        return TurnoResponse.from(turno);
    }
}
