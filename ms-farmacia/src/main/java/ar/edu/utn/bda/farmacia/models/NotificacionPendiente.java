package ar.edu.utn.bda.farmacia.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notificacion_pendiente")
@Getter @Setter @NoArgsConstructor
public class NotificacionPendiente {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "dispensacion_id", nullable = false, unique = true)
    private Dispensacion dispensacion;

    @Column(name = "prescripcion_id", nullable = false)
    private Long prescripcionId;

    @Column(name = "solicitud_id", nullable = false)
    private UUID solicitudId;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_objetivo", nullable = false, length = 20)
    private EstadoObjetivo estadoObjetivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_envio", nullable = false, length = 30)
    private EstadoEnvio estadoEnvio = EstadoEnvio.PENDIENTE;

    @Column(nullable = false)
    private int intentos = 0;

    @Column(name = "ultimo_error", columnDefinition = "text")
    private String ultimoError;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PreUpdate
    void alActualizar() {
        this.fechaActualizacion = LocalDateTime.now();
    }
}
