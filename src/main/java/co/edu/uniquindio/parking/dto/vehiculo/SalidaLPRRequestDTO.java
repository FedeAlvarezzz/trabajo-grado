package co.edu.uniquindio.parking.dto.vehiculo;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record SalidaLPRRequestDTO(
        @NotBlank(message = "La placa es obligatoria")
        @Pattern(regexp = "(?i)^[A-Z]{3}[0-9]{2}[0-9A-Z]?$", message = "Formato de placa inválido")
        String placa,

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
        String rutaImagen
) {}