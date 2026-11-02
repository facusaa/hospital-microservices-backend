package ar.edu.utn.bda.farmacia.repositories;

import ar.edu.utn.bda.farmacia.models.Dispensacion;
import ar.edu.utn.bda.farmacia.models.EstadoDispensacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface DispensacionRepository extends JpaRepository<Dispensacion, Long> {
    Optional<Dispensacion> findBySolicitudId(UUID solicitudId);
    Optional<Dispensacion> findFirstByPrescripcionIdAndEstadoIn(Long prescripcionId, Collection<EstadoDispensacion> estados);
}
