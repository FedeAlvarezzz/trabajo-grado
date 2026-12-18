package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.Celda;
import co.edu.uniquindio.parking.model.enums.EstadoCelda;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CeldaRepository extends JpaRepository<Celda, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Celda> findFirstByEstadoAndTipoPermitidoOrderByCodigoAsc(
            EstadoCelda estado, TipoVehiculo tipoPermitido
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Celda c WHERE c.idCelda = :idCelda")
    Optional<Celda> findByIdWithLock(@Param("idCelda") String idCelda);

    Optional<Celda> findByCodigo(String codigo);
    List<Celda> findAllByOrderByCodigoAsc();
    List<Celda> findByZonaOrderByCodigoAsc(String zona);
    long countByEstado(EstadoCelda estado);
    long countByTipoPermitidoAndEstado(TipoVehiculo tipoPermitido, EstadoCelda estado);
}