package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.Tarifa;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TarifaRepository extends JpaRepository<Tarifa, String> {
    @EntityGraph(attributePaths = "tramos")
    Optional<Tarifa> findFirstByTipoVehiculoAndActivaTrueOrderByVigenciaDesdeDesc(TipoVehiculo tipoVehiculo);

    @EntityGraph(attributePaths = "tramos")
    List<Tarifa> findByActivaTrue();

    @EntityGraph(attributePaths = "tramos")
    List<Tarifa> findByTipoVehiculoOrderByVigenciaDesdeDesc(TipoVehiculo tipoVehiculo);
}