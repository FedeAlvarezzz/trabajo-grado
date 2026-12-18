package co.edu.uniquindio.parking.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Intervalo de tiempo configurable dentro de una tarifa (ej. 1 a 10 min = $1.000, 11 a 70 min = $1.600).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "tramos_tarifa")
public class TramoTarifa {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_tramo", nullable = false, length = 36)
    private String idTramo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tarifa_id", nullable = false)
    private Tarifa tarifa;

    @Column(name = "minuto_desde", nullable = false)
    private Integer minutoDesde;

    @Column(name = "minuto_hasta", nullable = false)
    private Integer minutoHasta;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Column(length = 100)
    private String descripcion;
}
