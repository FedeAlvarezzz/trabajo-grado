package co.edu.uniquindio.parking.dto.pago;

import co.edu.uniquindio.parking.model.enums.EntornoPago;
import co.edu.uniquindio.parking.model.enums.EstadoPago;
import co.edu.uniquindio.parking.model.enums.MetodoPago;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PagoResponseDTO(
        String idPago,
        String idTicket,
        String placa,
        BigDecimal montoTotal,
        MetodoPago metodoPago,
        String pasarela,
        EntornoPago entornoPago,
        String tokenPasarela,
        String codigoAutorizacion,
        EstadoPago estado,
        LocalDateTime fechaPago,
        LocalDateTime horaMaxSalida,
        boolean salidaHabilitada
) {}