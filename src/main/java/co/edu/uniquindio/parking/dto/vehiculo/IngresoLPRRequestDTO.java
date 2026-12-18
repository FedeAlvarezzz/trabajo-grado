package co.edu.uniquindio.parking.dto.vehiculo;

import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import co.edu.uniquindio.parking.util.PlacaUtils;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record IngresoLPRRequestDTO(
        @NotBlank(message = "La placa es obligatoria")
        @Pattern(
                regexp = PlacaUtils.PLACA_COLOMBIA_REGEX,
                message = "Formato de placa colombiana inválido (ej. ABC123, ABC12D o ABC12)"
        )
        String placa,

        @NotNull(message = "El tipo de vehículo es obligatorio")
        TipoVehiculo tipoVehiculo,

        @NotBlank(message = "El identificador del punto de captura es obligatorio")
        @Size(max = 50)
        String puntoCaptura,

        @NotNull(message = "La confianza de lectura OCR es obligatoria")
        @DecimalMin("0.0") @DecimalMax("100.0")
        BigDecimal confianzaPlaca,

        @NotNull(message = "El tiempo de procesamiento es obligatorio")
        @Min(0)
        Integer tiempoProcesamientoMs,

        @Size(max = 255)
        String rutaImagen,

        // Permite conservar la hora original de captura cuando el módulo LPR reintenta en diferido (RN-04)
        @PastOrPresent(message = "La fecha de captura no puede ser futura")
        LocalDateTime fechaCaptura
) {
    public IngresoLPRRequestDTO {
        placa = PlacaUtils.normalizar(placa);
    }
}