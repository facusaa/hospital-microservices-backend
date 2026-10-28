package ar.edu.utn.bda.atencion.repositories;

import ar.edu.utn.bda.atencion.models.Prescripcion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PrescripcionRepository extends JpaRepository<Prescripcion, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Prescripcion p where p.id = :id")
    Optional<Prescripcion> findByIdForUpdate(@Param("id") Long id);
}
