package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.EntornoPago;
import co.edu.uniquindio.parking.model.enums.EstadoPago;
import co.edu.uniquindio.parking.model.enums.MetodoPago;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "pagos")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_pago", nullable = false, length = 36)
    private String idPago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Column(name = "monto_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 30)
    private MetodoPago metodoPago;

    @Column(nullable = false, length = 30)
    private String pasarela;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "entorno_pago", nullable = false, length = 15)
    private EntornoPago entornoPago = EntornoPago.SANDBOX;

    // Clave de idempotencia devuelta por la pasarela Sandbox (CU-03 / CU-06)
    @Column(name = "token_pasarela", unique = true, length = 100)
    private String tokenPasarela;

    @Column(name = "codigo_autorizacion", length = 50)
    private String codigoAutorizacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPago estado;

    @Column(name = "fecha_pago", nullable = false)
    private LocalDateTime fechaPago;
}