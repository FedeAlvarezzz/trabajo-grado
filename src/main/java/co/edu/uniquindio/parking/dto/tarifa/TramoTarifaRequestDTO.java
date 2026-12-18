package co.edu.uniquindio.parking.dto.tarifa;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TramoTarifaRequestDTO(
        @NotNull(message = "El minuto inicial del tramo es obligatorio")
        @Min(value = 1, message = "El minuto inicial debe ser al menos 1")
        Integer minutoDesde,

        @NotNull(message = "El minuto final del tramo es obligatorio")
        @Min(value = 1, message = "El minuto final debe ser al menos 1")
        @Max(value = 1439, message = "El minuto final de un tramo debe ser menor a 1440 (24 horas)")
        Integer minutoHasta,

        @NotNull(message = "El valor del tramo es obligatorio")
        @Positive(message = "El valor del tramo debe ser mayor a 0")
        BigDecimal valor,

        @Size(max = 100)
        String descripcion
) {}
