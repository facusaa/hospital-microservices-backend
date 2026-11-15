package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.PacienteRequest;
import ar.edu.utn.bda.atencion.dto.PacienteResponse;
import ar.edu.utn.bda.atencion.models.Paciente;
import ar.edu.utn.bda.atencion.repositories.PacienteRepository;
import ar.edu.utn.bda.atencion.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.atencion.exceptions.ReglaNegocioVioladaException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;

    public PacienteService(PacienteRepository pacienteRepository) {
        this.pacienteRepository = pacienteRepository;
    }

    @Transactional
    public PacienteResponse registrarPaciente(PacienteRequest req) {
        if (pacienteRepository.existsByDni(req.dni())) {
            throw new ReglaNegocioVioladaException(
                    "PACIENTE_DNI_DUPLICADO",
                    "Ya existe un paciente registrado con el DNI " + req.dni());
        }

        Paciente p = new Paciente();
        p.setDni(req.dni());
        p.setNombreCompleto(req.nombreCompleto());
        p.setFechaNacimiento(req.fechaNacimiento());

        Paciente guardado = pacienteRepository.save(p);
        return PacienteResponse.from(guardado);
    }

    @Transactional(readOnly = true)
    public PacienteResponse obtenerPorId(Long id) {
        Paciente p = pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el paciente con ID " + id));
        return PacienteResponse.from(p);
    }
}
