package ar.edu.utn.bda.farmacia.repositories;

import ar.edu.utn.bda.farmacia.models.EstadoEnvio;
import ar.edu.utn.bda.farmacia.models.NotificacionPendiente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificacionPendienteRepository extends JpaRepository<NotificacionPendiente, Long> {
    Optional<NotificacionPendiente> findByDispensacionId(Long dispensacionId);
    List<NotificacionPendiente> findByEstadoEnvioAndFechaActualizacionBeforeOrderByIdAsc(EstadoEnvio estado, LocalDateTime limite);
}
