package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "registros_auditoria")
public class RegistroAuditoria {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_registro", nullable = false, length = 36)
    private Integer idRegistro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehiculo_placa", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "celda_id", nullable = false)
    private Celda celda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tarifa_id", nullable = false)
    private Tarifa tarifa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDateTime fechaIngreso;

    @Column(name = "fecha_salida")
    private LocalDateTime fechaSalida;

    @Column(name = "fecha_limite_salida")
    private LocalDateTime fechaLimiteSalida;

    @Column(name = "valor_calculado", precision = 10, scale = 2)
    private BigDecimal valorCalculado;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAcceso estado = EstadoAcceso.ACTIVO;

    @Column
    private String observaciones;

    @Builder.Default
    @OneToMany(mappedBy = "registroAuditoria", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<ModuloLPR> capturas = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "registroAuditoria", cascade = CascadeType.ALL)
    private List<Pago> pagos = new ArrayList<>();

    @Transient
    public long getTiempoTotalMinutos() {
        if (fechaIngreso == null) {
            return 0L;
        }
        LocalDateTime fin = (fechaSalida != null) ? fechaSalida : LocalDateTime.now();
        return Math.max(0L, Duration.between(fechaIngreso, fin).toMinutes());
    }
}