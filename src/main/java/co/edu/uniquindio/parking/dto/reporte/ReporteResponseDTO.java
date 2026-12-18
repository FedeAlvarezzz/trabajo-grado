package co.edu.uniquindio.parking.dto.reporte;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteResponseDTO(
        TipoReporte tipo,
        LocalDateTime desde,
        LocalDateTime hasta,
        ResumenTotalesDTO resumenTotales,
        List<?> registros,
        List<SerieGraficoDTO> seriesGraficos
) {}