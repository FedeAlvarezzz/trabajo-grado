package co.edu.uniquindio.parking.dto.tarifa;

import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record TarifaResponseDTO(
        String idTarifa,
        TipoVehiculo tipoVehiculo,
        BigDecimal valorFraccion,
        BigDecimal valorHora,
        BigDecimal tarifaPlena,
        Integer minutosFraccion,
        Integer minutosCortesia,
        Integer minutosGracia,
        Integer minutosToleranciaHora,
        List<TramoTarifaResponseDTO> tramos,
        LocalDateTime vigenciaDesde,
        LocalDateTime vigenciaHasta,
        Boolean activa
) {}