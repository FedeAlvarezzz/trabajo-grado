package co.edu.uniquindio.parking.dto.reporte;

import java.time.LocalDateTime;

public record AuditoriaItemDTO(
        String idAuditoria,
        String username,
        String accion,
        String entidadAfectada,
        String idRegistroAfectado,
        String motivo,
        LocalDateTime fechaHora,
        String direccionIp
) {}