package co.edu.uniquindio.parking.dto.reporte;

import java.math.BigDecimal;

public record ResumenTotalesDTO(
        long totalTickets,
        BigDecimal totalRecaudoPagos,
        BigDecimal totalReliquidaciones,
        long totalCapturasLpr,
        double tasaExitoLprPorcentaje,
        double tiempoPromedioLprMs
) {}