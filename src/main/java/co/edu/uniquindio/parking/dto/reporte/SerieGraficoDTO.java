package co.edu.uniquindio.parking.dto.reporte;

import java.math.BigDecimal;

public record SerieGraficoDTO(
        String etiqueta,
        BigDecimal valor
) {}