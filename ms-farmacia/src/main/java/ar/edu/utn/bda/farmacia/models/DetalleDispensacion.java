package ar.edu.utn.bda.farmacia.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "detalle_dispensacion")
@Getter @Setter @NoArgsConstructor
public class DetalleDispensacion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "dispensacion_id", nullable = false)
    private Dispensacion dispensacion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "lote_stock_id", nullable = false)
    private LoteStock loteStock;

    @Column(name = "cantidad_descontada", nullable = false)
    private Integer cantidadDescontada;
}
