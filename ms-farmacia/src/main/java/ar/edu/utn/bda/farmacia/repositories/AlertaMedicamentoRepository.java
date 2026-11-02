package ar.edu.utn.bda.farmacia.repositories;

import ar.edu.utn.bda.farmacia.models.AlertaMedicamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertaMedicamentoRepository extends JpaRepository<AlertaMedicamento, Long> {
    List<AlertaMedicamento> findByMedicamentoId(Long medicamentoId);
    List<AlertaMedicamento> findByMedicamentoIdAndActivaTrue(Long medicamentoId);
    Optional<AlertaMedicamento> findFirstByMedicamentoIdAndActivaTrue(Long medicamentoId);
    long countByMedicamentoIdAndActivaTrue(Long medicamentoId);
}
