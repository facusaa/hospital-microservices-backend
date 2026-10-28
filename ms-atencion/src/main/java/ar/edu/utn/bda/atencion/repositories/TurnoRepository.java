package ar.edu.utn.bda.atencion.repositories;

import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Turno;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface TurnoRepository extends JpaRepository<Turno, Long> {

    @Query("""
            select count(t) > 0 from Turno t
            where t.profesional.id = :profesionalId
              and t.estado <> :excluido
              and t.fechaHoraInicio < :fin
              and t.fechaHoraFin > :inicio
            """)
    boolean existeSuperposicion(@Param("profesionalId") Long profesionalId,
                                @Param("inicio") LocalDateTime inicio,
                                @Param("fin") LocalDateTime fin,
                                @Param("excluido") EstadoTurno excluido);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Turno t where t.id = :id")
    Optional<Turno> findByIdForUpdate(@Param("id") Long id);
}
