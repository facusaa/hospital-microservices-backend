package ar.edu.utn.bda.atencion.repositories;

import ar.edu.utn.bda.atencion.models.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    boolean existsByDni(String dni);
}
