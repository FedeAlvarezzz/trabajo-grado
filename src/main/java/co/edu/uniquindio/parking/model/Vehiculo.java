package co.edu.uniquindio.parking.model;

import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "vehiculos")
public class Vehiculo {

    @Id
    @Column(name = "placa", nullable = false, length = 10, unique = true)
    private String placa;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_vehiculo", nullable = false, length = 20)
    private TipoVehiculo tipoVehiculo;

}