package ar.edu.utn.bda.farmacia.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "medicamento")
@Getter @Setter @NoArgsConstructor
public class Medicamento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_catalogo", nullable = false, unique = true, length = 50)
    private String codigoCatalogo;

    @Column(name = "nombre_comercial", nullable = false, length = 120)
    private String nombreComercial;

    @Column(name = "principio_activo", nullable = false, length = 120)
    private String principioActivo;

    @Column(name = "termino_busqueda_fda", nullable = false, length = 120)
    private String terminoBusquedaFda;

    @Column(name = "ndc_referencia", length = 50)
    private String ndcReferencia;

    @Column(nullable = false, length = 100)
    private String presentacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_revision_fda", nullable = false, length = 35)
    private EstadoRevisionFda estadoRevisionFda = EstadoRevisionFda.PENDIENTE_INICIAL;

    @Column(name = "fecha_ultima_consulta_fda")
    private LocalDateTime fechaUltimaConsultaFda;
}
