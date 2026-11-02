package ar.edu.utn.bda.farmacia.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "alerta_medicamento")
@Getter @Setter @NoArgsConstructor
public class AlertaMedicamento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false)
    private Medicamento medicamento;

    @Column(name = "recall_number", nullable = false, length = 60)
    private String recallNumber;

    @Column(nullable = false, length = 20)
    private String clasificacion;

    @Column(name = "estado_fda", nullable = false, length = 30)
    private String estadoFda;

    @Column(name = "motivo_retiro", nullable = false, columnDefinition = "text")
    private String motivoRetiro;

    @Column(name = "code_info_lotes", columnDefinition = "text")
    private String codeInfoLotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AlcanceAlerta alcance;

    @Column(nullable = false)
    private boolean activa = true;

    @Column(name = "fecha_deteccion", nullable = false)
    private LocalDateTime fechaDeteccion;
}
