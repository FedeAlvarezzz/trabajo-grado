package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.TipoEventoLPR;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "modulo_lpr")
public class ModuloLPR {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_punto", nullable = false, length = 36)
    private String idPunto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registro_id")
    private RegistroAuditoria registroAuditoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evento", nullable = false, length = 15)
    private TipoEventoLPR tipoEvento;

    @Column(name = "placa_reconocida", length = 15)
    private String placaReconocida;

    @Column(name = "confianza_placa", nullable = false, precision = 5, scale = 2)
    private BigDecimal confianzaPlaca;

    @Column(name = "tiempo_procesamiento_ms", nullable = false)
    private Integer tiempoProcesamientoMs;

    @Builder.Default
    @Column(nullable = false)
    private Boolean exitosa = true;

    @Column(name = "ruta_imagen")
    private String rutaImagen;

    @Column(name = "fecha_captura", nullable = false)
    private LocalDateTime fechaCaptura;

}