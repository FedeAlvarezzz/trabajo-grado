package co.edu.uniquindio.parking.dto.vehiculo;

import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import java.time.LocalDateTime;

public record SalidaResponseDTO(
        String idTicket,
        String placa,
        String codigoCelda,
        boolean salidaAutorizada,
        boolean ticketFinalizado,
        boolean requiereReliquidacion,
        LocalDateTime horaEgreso,
        EstadoAcceso estadoTicket,
        String mensaje
) {}