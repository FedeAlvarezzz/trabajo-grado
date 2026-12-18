package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.Pago;
import co.edu.uniquindio.parking.model.enums.EstadoPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, String> {
    List<Pago> findByTicketIdTicketOrderByFechaPagoDesc(String idTicket);
    boolean existsByTokenPasarela(String tokenPasarela);
    Optional<Pago> findByTokenPasarela(String tokenPasarela);
    List<Pago> findByEstadoAndFechaPagoBetweenOrderByFechaPagoDesc(EstadoPago estado, LocalDateTime inicio, LocalDateTime fin);

    @Query("SELECT SUM(p.montoTotal) FROM Pago p WHERE p.estado = :estado AND p.fechaPago BETWEEN :inicio AND :fin")
    Optional<BigDecimal> sumarRecaudoPorEstadoYFechas(
            @Param("estado") EstadoPago estado,
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin
    );

    @Query("SELECT SUM(p.montoTotal) FROM Pago p WHERE p.ticket.idTicket = :idTicket AND p.estado = :estado")
    Optional<BigDecimal> sumarMontoPagadoPorTicket(
            @Param("idTicket") String idTicket,
            @Param("estado") EstadoPago estado
    );
}