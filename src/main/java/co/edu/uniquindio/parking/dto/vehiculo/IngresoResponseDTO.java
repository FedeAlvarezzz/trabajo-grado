package co.edu.uniquindio.parking.dto.vehiculo;

import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import co.edu.uniquindio.parking.model.enums.OrigenIngreso;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import java.time.LocalDateTime;

public record IngresoResponseDTO(
        String idTicket,
        String placa,
        TipoVehiculo tipoVehiculo,
        String idCelda,
        String codigoCelda,
        String zonaCelda,
        LocalDateTime horaIngreso,
        OrigenIngreso origenIngreso,
        EstadoAcceso estado
) {}