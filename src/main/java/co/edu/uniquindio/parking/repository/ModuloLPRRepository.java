package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.ModuloLPR;
import co.edu.uniquindio.parking.model.enums.TipoEventoLPR;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ModuloLPRRepository extends JpaRepository<ModuloLPR, String> {
    List<ModuloLPR> findByTicketIdTicketOrderByFechaCapturaAsc(String idTicket);
    List<ModuloLPR> findByExitosaFalseOrderByFechaCapturaDesc();
    List<ModuloLPR> findByTipoEventoAndFechaCapturaBetween(TipoEventoLPR tipoEvento, LocalDateTime inicio, LocalDateTime fin);
    long countByExitosaAndFechaCapturaBetween(Boolean exitosa, LocalDateTime inicio, LocalDateTime fin);

    @Query("SELECT AVG(m.tiempoProcesamientoMs) FROM ModuloLPR m WHERE m.fechaCaptura BETWEEN :inicio AND :fin")
    Optional<Double> calcularTiempoPromedioProcesamientoMs(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin
    );
}