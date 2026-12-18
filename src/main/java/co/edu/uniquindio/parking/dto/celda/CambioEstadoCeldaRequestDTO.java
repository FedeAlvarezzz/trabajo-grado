package co.edu.uniquindio.parking.dto.celda;

import co.edu.uniquindio.parking.model.enums.EstadoCelda;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CambioEstadoCeldaRequestDTO(
        @NotNull(message = "El nuevo estado es obligatorio")
        EstadoCelda nuevoEstado,

        @NotBlank(message = "El motivo es obligatorio para auditoría")
        @Size(max = 255)
        String motivo
) {}