package co.edu.uniquindio.parking.dto.celda;

import java.util.List;

public record OcupacionResumenResponseDTO(
        long totalCeldas,
        long celdasLibres,
        long celdasOcupadas,
        long celdasMantenimiento,
        double porcentajeOcupacion,
        List<CeldaOcupacionDTO> celdas
) {}