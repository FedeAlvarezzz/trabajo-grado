package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.Reliquidacion;
import co.edu.uniquindio.parking.model.enums.EstadoReliquidacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReliquidacionRepository extends JpaRepository<Reliquidacion, String> {
    Optional<Reliquidacion> findByTicketIdTicketAndEstado(String idTicket, EstadoReliquidacion estado);
    List<Reliquidacion> findByTicketIdTicketOrderByFechaReliquidacionDesc(String idTicket);
    boolean existsByTicketIdTicketAndEstado(String idTicket, EstadoReliquidacion estado);
}