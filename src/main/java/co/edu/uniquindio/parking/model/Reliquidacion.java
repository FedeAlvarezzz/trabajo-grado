package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.EstadoReliquidacion;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "reliquidaciones")
public class Reliquidacion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_reliquidacion", nullable = false, length = 36)
    private String idReliquidacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    // NULL hasta que el conductor pague el excedente en Sandbox (CU-06)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pago_id", unique = true)
    private Pago pago;

    @Column(name = "minutos_excedente", nullable = false)
    private Integer minutosExcedente;

    @Column(name = "monto_adicional", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoAdicional;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReliquidacion estado = EstadoReliquidacion.PENDIENTE;

    @Column(name = "fecha_reliquidacion", nullable = false)
    private LocalDateTime fechaReliquidacion;
}