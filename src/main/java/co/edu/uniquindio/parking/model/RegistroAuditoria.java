package co.edu.uniquindio.parking.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "auditorias")
public class RegistroAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_auditoria", nullable = false, length = 36)
    private String idAuditoria;

    // 0..1: NULL en eventos disparados automáticamente por el sistema/LPR
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 50)
    private String accion;

    @Column(name = "entidad_afectada", nullable = false, length = 30)
    private String entidadAfectada;

    @Column(name = "id_registro_afectado", nullable = false, length = 100)
    private String idRegistroAfectado;

    @Column(length = 255)
    private String motivo;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "direccion_ip", length = 45)
    private String direccionIp;
}