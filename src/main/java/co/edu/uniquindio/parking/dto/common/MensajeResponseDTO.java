package co.edu.uniquindio.parking.dto.common;

import java.time.LocalDateTime;

public record MensajeResponseDTO(
        String mensaje,
        LocalDateTime timestamp
) {
}
