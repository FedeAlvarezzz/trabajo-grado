package co.edu.uniquindio.parking.dto.tarifa;

import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TarifaRequestDTO(
        @NotNull(message = "El tipo de vehículo es obligatorio")
        TipoVehiculo tipoVehiculo,

        @NotNull @DecimalMin(value = "0.0", message = "El valor por fracción no puede ser negativo")
        BigDecimal valorFraccion,

        @NotNull @DecimalMin(value = "0.0", message = "El valor por hora no puede ser negativo")
        BigDecimal valorHora,

        @NotNull @DecimalMin(value = "0.0", message = "La tarifa plena no puede ser negativa")
        BigDecimal tarifaPlena,

        @NotNull @Min(value = 1, message = "Los minutos de fracción deben ser mayores a 0")
        Integer minutosFraccion,

        @NotNull @Min(value = 0, message = "Los minutos de gracia no pueden ser negativos")
        Integer minutosGracia,

        @Size(max = 255)
        String motivo
) {}