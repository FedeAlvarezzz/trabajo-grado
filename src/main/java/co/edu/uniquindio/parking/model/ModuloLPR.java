package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.TipoEventoLPR;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "modulo_lpr")
public class ModuloLPR {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_captura", nullable = false, length = 36)
    private String idCaptura;

    // Identificador de cámara (ej. "CAM_ENTRADA_01", "CAM_SALIDA_01")
    @Column(name = "punto_captura", nullable = false, length = 50)
    private String puntoCaptura;

    // 0..1: NULL si el OCR falló y no se abrió o cerró un Ticket
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id")
    private Ticket ticket;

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

    @Column(name = "ruta_imagen", length = 255)
    private String rutaImagen;

    @Column(name = "fecha_captura", nullable = false)
    private LocalDateTime fechaCaptura;
}