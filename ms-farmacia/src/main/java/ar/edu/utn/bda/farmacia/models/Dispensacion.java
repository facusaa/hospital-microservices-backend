package ar.edu.utn.bda.farmacia.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "dispensacion")
@Getter @Setter @NoArgsConstructor
public class Dispensacion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "solicitud_id", nullable = false, unique = true)
    private UUID solicitudId;

    @Column(name = "prescripcion_id", nullable = false)
    private Long prescripcionId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false)
    private Medicamento medicamento;

    @Column(name = "cantidad_total", nullable = false)
    private Integer cantidadTotal;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "usuario_farmacia", nullable = false, length = 50)
    private String usuarioFarmacia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private EstadoDispensacion estado;

    @Column(name = "motivo_rechazo", length = 150)
    private String motivoRechazo;

    @OneToMany(mappedBy = "dispensacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<DetalleDispensacion> detalles = new ArrayList<>();
}
