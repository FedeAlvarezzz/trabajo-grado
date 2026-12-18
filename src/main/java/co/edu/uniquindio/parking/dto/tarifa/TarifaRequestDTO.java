package co.edu.uniquindio.parking.dto.tarifa;

import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record TarifaRequestDTO(
        @NotNull(message = "El tipo de vehículo es obligatorio")
        TipoVehiculo tipoVehiculo,

        @NotNull @Positive(message = "El valor por fracción debe ser mayor a 0")
        BigDecimal valorFraccion,

        @NotNull @Positive(message = "El valor por hora debe ser mayor a 0")
        BigDecimal valorHora,

        @NotNull @Positive(message = "La tarifa plena debe ser mayor a 0")
        BigDecimal tarifaPlena,

        @NotNull @Min(value = 1, message = "Los minutos de fracción deben ser mayores a 0")
        Integer minutosFraccion,

        @NotNull @Min(value = 0, message = "Los minutos de cortesía no pueden ser negativos")
        Integer minutosCortesia,

        @NotNull @Min(value = 0, message = "Los minutos de gracia no pueden ser negativos")
        Integer minutosGracia,

        @NotNull @Min(value = 0, message = "La tolerancia por hora no puede ser negativa")
        @Max(value = 59, message = "La tolerancia por hora debe ser menor a 60 minutos")
        Integer minutosToleranciaHora,

        @Valid
        List<TramoTarifaRequestDTO> tramos,

        @Size(max = 255)
        String motivo
) {}