package ar.edu.utn.bda.farmacia.repositories;

import ar.edu.utn.bda.farmacia.models.Medicamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MedicamentoRepository extends JpaRepository<Medicamento, Long> {
    Optional<Medicamento> findByCodigoCatalogo(String codigoCatalogo);
    boolean existsByCodigoCatalogo(String codigoCatalogo);
}
