package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "tarifas")
public class Tarifa {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_tarifa", nullable = false, length = 36)
    private String idTarifa;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_vehiculo", nullable = false, length = 20)
    private TipoVehiculo tipoVehiculo;

    @Column(name = "valor_fraccion", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorFraccion;

    @Column(name = "valor_hora", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorHora;

    @Column(name = "tarifa_plena", nullable = false, precision = 10, scale = 2)
    private BigDecimal tarifaPlena;

    @Builder.Default
    @Column(name = "minutos_fraccion", nullable = false)
    private Integer minutosFraccion = 15;

    @Builder.Default
    @Column(name = "minutos_cortesia", nullable = false)
    private Integer minutosCortesia = 0;

    @Builder.Default
    @Column(name = "minutos_gracia_salida", nullable = false)
    private Integer minutosGracia = 15;

    @Builder.Default
    @Column(name = "minutos_tolerancia_hora", nullable = false)
    private Integer minutosToleranciaHora = 0;

    @Column(name = "vigencia_desde", nullable = false)
    private LocalDateTime vigenciaDesde;

    @Column(name = "vigencia_hasta")
    private LocalDateTime vigenciaHasta;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activa = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Builder.Default
    @OneToMany(mappedBy = "tarifa", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("minutoDesde ASC")
    private List<TramoTarifa> tramos = new ArrayList<>();
}