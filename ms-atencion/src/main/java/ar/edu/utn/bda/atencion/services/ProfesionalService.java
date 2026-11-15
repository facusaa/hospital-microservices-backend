package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.ProfesionalRequest;
import ar.edu.utn.bda.atencion.dto.ProfesionalResponse;
import ar.edu.utn.bda.atencion.models.Profesional;
import ar.edu.utn.bda.atencion.repositories.ProfesionalRepository;
import ar.edu.utn.bda.atencion.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.atencion.exceptions.ReglaNegocioVioladaException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfesionalService {

    private final ProfesionalRepository profesionalRepository;

    public ProfesionalService(ProfesionalRepository profesionalRepository) {
        this.profesionalRepository = profesionalRepository;
    }

    @Transactional
    public ProfesionalResponse registrarProfesional(ProfesionalRequest req) {
        if (profesionalRepository.existsByMatricula(req.matricula())) {
            throw new ReglaNegocioVioladaException(
                    "PROFESIONAL_MATRICULA_DUPLICADA",
                    "Ya existe un profesional registrado con la matrícula " + req.matricula());
        }

        Profesional p = new Profesional();
        p.setMatricula(req.matricula());
        p.setNombreCompleto(req.nombreCompleto());
        p.setEspecialidad(req.especialidad());
        p.setHabilitado(true);

        Profesional guardado = profesionalRepository.save(p);
        return ProfesionalResponse.from(guardado);
    }

    @Transactional(readOnly = true)
    public ProfesionalResponse obtenerPorId(Long id) {
        Profesional p = profesionalRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el profesional con ID " + id));
        return ProfesionalResponse.from(p);
    }
}
