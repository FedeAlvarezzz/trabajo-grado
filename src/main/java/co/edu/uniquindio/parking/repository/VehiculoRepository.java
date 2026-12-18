package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.Vehiculo;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VehiculoRepository extends JpaRepository<Vehiculo, String> {
        List<Vehiculo> findByTipoVehiculo(TipoVehiculo tipoVehiculo);
}