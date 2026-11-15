package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.ConsultaRequest;
import ar.edu.utn.bda.atencion.dto.ConsultaResponse;
import ar.edu.utn.bda.atencion.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.atencion.exceptions.ReglaNegocioVioladaException;
import ar.edu.utn.bda.atencion.models.Consulta;
import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Turno;
import ar.edu.utn.bda.atencion.repositories.ConsultaRepository;
import ar.edu.utn.bda.atencion.repositories.TurnoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ConsultaService {

    private final ConsultaRepository consultaRepository;
    private final TurnoRepository turnoRepository;
    private final Clock clock;

    public ConsultaService(ConsultaRepository consultaRepository,
                           TurnoRepository turnoRepository,
                           Clock clock) {
        this.consultaRepository = consultaRepository;
        this.turnoRepository = turnoRepository;
        this.clock = clock;
    }

    @Transactional
    public ConsultaResponse registrarConsulta(ConsultaRequest req, String usuarioAutenticado) {
        Turno turno = turnoRepository.findByIdForUpdate(req.turnoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el turno con ID " + req.turnoId()));

        if (turno.getEstado() == EstadoTurno.CANCELADO) {
            throw new ReglaNegocioVioladaException(
                    "TURNO_NO_PROGRAMADO",
                    "No se puede registrar una consulta sobre un turno que ha sido CANCELADO.");
        }

        if (turno.getEstado() == EstadoTurno.ATENDIDO || consultaRepository.existsByTurnoId(turno.getId())) {
            throw new ReglaNegocioVioladaException(
                    "CONSULTA_DUPLICADA",
                    "El turno ya fue atendido y posee una consulta registrada.");
        }

        String matricula = turno.getProfesional().getMatricula();
        ProfesionalAsignadoValidator.validar(
                matricula,
                usuarioAutenticado,
                "Solo el profesional asignado al turno (" + matricula + ") puede registrar la consulta.");

        turno.setEstado(EstadoTurno.ATENDIDO);
        turnoRepository.save(turno);

        Consulta consulta = new Consulta();
        consulta.setTurno(turno);
        consulta.setFechaHora(LocalDateTime.now(clock));
        consulta.setDiagnosticoObservaciones(req.diagnosticoObservaciones());

        Consulta guardada = consultaRepository.save(consulta);
        return ConsultaResponse.from(guardada);
    }

    @Transactional(readOnly = true)
    public ConsultaResponse obtenerPorId(Long id) {
        Consulta consulta = consultaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la consulta con ID " + id));
        return ConsultaResponse.from(consulta);
    }
}
