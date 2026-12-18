package co.edu.uniquindio.parking.dto.celda;

import co.edu.uniquindio.parking.model.enums.EstadoCelda;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import java.time.LocalDateTime;

public record CeldaOcupacionDTO(
        String idCelda,
        String codigo,
        String zona,
        TipoVehiculo tipoPermitido,
        EstadoCelda estado,
        String placaActual,
        LocalDateTime horaIngresoActual
) {}