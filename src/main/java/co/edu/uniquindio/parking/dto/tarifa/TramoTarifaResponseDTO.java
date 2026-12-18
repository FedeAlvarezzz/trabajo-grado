package co.edu.uniquindio.parking.dto.tarifa;

import java.math.BigDecimal;

public record TramoTarifaResponseDTO(
        String idTramo,
        Integer minutoDesde,
        Integer minutoHasta,
        BigDecimal valor,
        String descripcion
) {}
