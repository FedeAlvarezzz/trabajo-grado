package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.EstadoCelda;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "celdas")
public class Celda {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_celda", length = 36)
    private String idCelda;

    @Column(nullable = false, length = 15, unique = true)
    private String codigo;

    @Column(nullable = false, length = 30)
    private String zona;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_permitido", nullable = false, length = 20)
    private TipoVehiculo tipoPermitido;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCelda estado = EstadoCelda.LIBRE;
}