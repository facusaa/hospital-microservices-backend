package ar.edu.utn.bda.farmacia.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_farmacia")
@Getter @Setter @NoArgsConstructor
public class AuditoriaFarmacia {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_operacion", nullable = false, length = 40)
    private TipoOperacion tipoOperacion;

    @Column(name = "medicamento_id")
    private Long medicamentoId;

    @Column(nullable = false, length = 40)
    private String resultado;

    @Column(nullable = false, columnDefinition = "text")
    private String detalle;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;
}
