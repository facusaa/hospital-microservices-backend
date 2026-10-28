package ar.edu.utn.bda.atencion.repositories;

import ar.edu.utn.bda.atencion.models.Consulta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    boolean existsByTurnoId(Long turnoId);

    Optional<Consulta> findByTurnoId(Long turnoId);
}
