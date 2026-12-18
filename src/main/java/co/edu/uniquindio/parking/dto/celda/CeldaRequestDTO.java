package co.edu.uniquindio.parking.dto.celda;

import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CeldaRequestDTO(
        @NotBlank(message = "El código de la celda es obligatorio (ej. C-01)")
        @Size(max = 15)
        String codigo,

        @NotBlank(message = "La zona es obligatoria (ej. ZONA_A)")
        @Size(max = 30)
        String zona,

        @NotNull(message = "El tipo permitido es obligatorio")
        TipoVehiculo tipoPermitido
) {}