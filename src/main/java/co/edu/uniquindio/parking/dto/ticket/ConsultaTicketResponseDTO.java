package co.edu.uniquindio.parking.dto.ticket;

import co.edu.uniquindio.parking.model.enums.EstadoAcceso;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ConsultaTicketResponseDTO(
        String idTicket,
        String placa,
        TipoVehiculo tipoVehiculo,
        String codigoCelda,
        String zonaCelda,
        LocalDateTime horaIngreso,
        LocalDateTime horaConsulta,
        long tiempoTotalMinutos,
        long fraccionesCobradas,
        BigDecimal valorHoraAplicado,
        BigDecimal valorFraccionAplicado,
        BigDecimal tarifaPlenaAplicada,
        BigDecimal valorEstimado,
        EstadoAcceso estado,
        LocalDateTime horaMaxSalida
) {}