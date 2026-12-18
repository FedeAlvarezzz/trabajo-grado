package co.edu.uniquindio.parking.dto.pago;

import jakarta.validation.constraints.NotBlank;

public record RecalcularPagoRequestDTO(
        @NotBlank(message = "El idTicket es obligatorio")
        String idTicket
) {}