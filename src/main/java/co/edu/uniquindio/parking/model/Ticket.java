package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import co.edu.uniquindio.parking.model.enums.OrigenIngreso;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_ticket", nullable = false, length = 36)
    private String idTicket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehiculo_placa", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "celda_id", nullable = false)
    private Celda celda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tarifa_id", nullable = false)
    private Tarifa tarifa;

    // 0..1: NULL en ingresos automáticos LPR; se llena en contingencia manual (CU-07)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "origen_ingreso", nullable = false, length = 20)
    private OrigenIngreso origenIngreso = OrigenIngreso.LPR;

    @Column(name = "hora_ingreso", nullable = false)
    private LocalDateTime horaIngreso;

    @Column(name = "hora_egreso")
    private LocalDateTime horaEgreso;

    @Column(name = "hora_max_salida")
    private LocalDateTime horaMaxSalida;

    @Column(name = "valor_calculado", precision = 10, scale = 2)
    private BigDecimal valorCalculado;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAcceso estado = EstadoAcceso.ACTIVO;

    @Column(length = 255)
    private String observaciones;

    @Builder.Default
    @OneToMany(mappedBy = "ticket", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<ModuloLPR> capturas = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL)
    private List<Pago> pagos = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL)
    private List<Reliquidacion> reliquidaciones = new ArrayList<>();

    @Transient
    public long getTiempoTotalMinutos() {
        if (horaIngreso == null) {
            return 0L;
        }
        LocalDateTime fin = (horaEgreso != null) ? horaEgreso : LocalDateTime.now();
        return Math.max(0L, Duration.between(horaIngreso, fin).toMinutes());
    }
}