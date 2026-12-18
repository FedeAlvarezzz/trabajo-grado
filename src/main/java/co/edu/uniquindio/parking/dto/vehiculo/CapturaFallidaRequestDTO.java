package co.edu.uniquindio.parking.dto.vehiculo;

import co.edu.uniquindio.parking.model.enums.TipoEventoLPR;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CapturaFallidaRequestDTO(
        @NotBlank(message = "El punto de captura es obligatorio")
        @Size(max = 50)
        String puntoCaptura,

        @NotNull(message = "El tipo de evento (ENTRADA/SALIDA) es obligatorio")
        TipoEventoLPR tipoEvento,

        @Size(max = 15)
        String placaParcial,

        @NotNull @DecimalMin("0.0") @DecimalMax("100.0")
        BigDecimal confianzaPlaca,

        @NotNull @Min(0)
        Integer tiempoProcesamientoMs,

        @Size(max = 255)
        String rutaImagen
) {}