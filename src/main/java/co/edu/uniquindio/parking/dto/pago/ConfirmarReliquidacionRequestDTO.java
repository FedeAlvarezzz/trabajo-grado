package co.edu.uniquindio.parking.dto.pago;

import co.edu.uniquindio.parking.model.enums.MetodoPago;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConfirmarReliquidacionRequestDTO(
        @NotBlank(message = "El idTicket es obligatorio")
        String idTicket,

        @NotBlank(message = "El idReliquidacion es obligatorio")
        String idReliquidacion,

        @NotBlank(message = "El token de la pasarela es obligatorio")
        @Size(max = 100)
        String tokenPasarela,

        @NotNull(message = "El método de pago es obligatorio")
        MetodoPago metodoPago,

        @NotBlank(message = "La pasarela Sandbox es obligatoria")
        @Size(max = 30)
        String pasarela,

        Boolean simularRechazo
) {}