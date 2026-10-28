package ar.edu.utn.bda.atencion.models;

import ar.edu.utn.bda.common.enums.EstadoPrescripcion;
import ar.edu.utn.bda.common.enums.EstadoValidacionFarmacia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "prescripcion")
@Getter
@Setter
@NoArgsConstructor
public class Prescripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consulta_id", nullable = false)
    private Consulta consulta;

    @Column(name = "medicamento_codigo", nullable = false, length = 50)
    private String medicamentoCodigo;

    @Column(name = "cantidad_indicada", nullable = false)
    private int cantidadIndicada;

    @Column(name = "duracion_dias", nullable = false)
    private int duracionDias;

    @Column(name = "posologia")
    private String posologia;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoPrescripcion estado = EstadoPrescripcion.EMITIDA;

    @Enumerated(EnumType.STRING)
    @Column(name = "validacion_farmacia", nullable = false, length = 20)
    private EstadoValidacionFarmacia validacionFarmacia;

    @Column(name = "dispensacion_id_remota")
    private Long dispensacionIdRemota;

    @Column(name = "ultima_solicitud_id")
    private UUID ultimaSolicitudId;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}
