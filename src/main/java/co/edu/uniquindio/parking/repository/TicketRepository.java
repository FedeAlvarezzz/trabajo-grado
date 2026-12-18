package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.Ticket;
import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, String> {

    boolean existsByVehiculoPlacaAndEstadoIn(String placa, List<EstadoAcceso> estados);
    Optional<Ticket> findByVehiculoPlacaAndEstadoIn(String placa, List<EstadoAcceso> estados);

    @Query("""
           SELECT DISTINCT t FROM Ticket t
           JOIN FETCH t.vehiculo
           JOIN FETCH t.celda
           JOIN FETCH t.tarifa tar
           LEFT JOIN FETCH tar.tramos
           WHERE t.vehiculo.placa = :placa AND t.estado IN :estados
           """)
    Optional<Ticket> findTicketAbiertoConDetalles(
            @Param("placa") String placa,
            @Param("estados") List<EstadoAcceso> estados
    );

    Optional<Ticket> findByCeldaIdCeldaAndEstadoIn(String idCelda, List<EstadoAcceso> estados);
    List<Ticket> findByEstadoInOrderByHoraIngresoDesc(List<EstadoAcceso> estados);
    List<Ticket> findByHoraIngresoBetweenOrderByHoraIngresoDesc(LocalDateTime inicio, LocalDateTime fin);
    List<Ticket> findByVehiculoPlacaOrderByHoraIngresoDesc(String placa);
}