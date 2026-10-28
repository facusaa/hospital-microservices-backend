package ar.edu.utn.bda.atencion.repositories;

import ar.edu.utn.bda.atencion.models.Profesional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProfesionalRepository extends JpaRepository<Profesional, Long> {

    boolean existsByMatricula(String matricula);

    Optional<Profesional> findByMatricula(String matricula);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Profesional p where p.id = :id")
    Optional<Profesional> findByIdForUpdate(@Param("id") Long id);
}
