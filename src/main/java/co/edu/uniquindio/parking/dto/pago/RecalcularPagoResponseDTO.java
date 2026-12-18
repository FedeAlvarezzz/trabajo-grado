package co.edu.uniquindio.parking.dto.pago;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecalcularPagoResponseDTO(
        String idTicket,
        String placa,
        long tiempoTotalMinutos,
        BigDecimal montoVigenteExacto,
        boolean esReliquidacion,
        LocalDateTime fechaCalculo
) {}