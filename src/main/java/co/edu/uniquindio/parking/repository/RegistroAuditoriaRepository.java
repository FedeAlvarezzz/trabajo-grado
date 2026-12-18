package co.edu.uniquindio.parking.repository;

import co.edu.uniquindio.parking.model.RegistroAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, String> {
    List<RegistroAuditoria> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime inicio, LocalDateTime fin);
    List<RegistroAuditoria> findByEntidadAfectadaAndIdRegistroAfectadoOrderByFechaHoraDesc(String entidadAfectada, String idRegistroAfectado);
    List<RegistroAuditoria> findByUsuarioIdUsuarioOrderByFechaHoraDesc(String idUsuario);
}