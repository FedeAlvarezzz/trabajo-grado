package co.edu.uniquindio.parking.dto.ticket;

import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import co.edu.uniquindio.parking.model.enums.EstadoReliquidacion;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReliquidacionResponseDTO(
        String idReliquidacion,
        String idTicket,
        String placa,
        LocalDateTime horaMaxSalidaAnterior,
        int minutosVencidos,
        BigDecimal montoExcedente,
        EstadoAcceso estadoTicket,
        EstadoReliquidacion estadoReliquidacion,
        LocalDateTime fechaReliquidacion
) {}