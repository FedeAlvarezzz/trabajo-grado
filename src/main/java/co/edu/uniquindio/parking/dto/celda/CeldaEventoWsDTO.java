package co.edu.uniquindio.parking.dto.celda;

import co.edu.uniquindio.parking.model.enums.EstadoCelda;
import java.time.LocalDateTime;

public record CeldaEventoWsDTO(
        String idCelda,
        String codigo,
        EstadoCelda nuevoEstado,
        String placaActual,
        LocalDateTime timestamp
) {}