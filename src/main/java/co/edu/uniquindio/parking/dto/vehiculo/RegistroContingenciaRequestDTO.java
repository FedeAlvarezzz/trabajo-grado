package co.edu.uniquindio.parking.dto.vehiculo;

import co.edu.uniquindio.parking.model.enums.MetodoPago;
import co.edu.uniquindio.parking.model.enums.TipoEventoLPR;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import jakarta.validation.constraints.*;

public record RegistroContingenciaRequestDTO(
        @NotBlank(message = "La placa es obligatoria")
        @Pattern(regexp = "(?i)^[A-Z]{3}[0-9]{2}[0-9A-Z]?$", message = "Formato de placa inválido")
        String placa,

        @NotNull(message = "El tipo de evento (ENTRADA/SALIDA) es obligatorio")
        TipoEventoLPR tipoEvento,

        // Requerido en el servicio cuando tipoEvento == ENTRADA
        TipoVehiculo tipoVehiculo,

        // Opcional en ENTRADA: permite al operario elegir celda manualmente
        String idCelda,

        // Opcional en SALIDA: útil si el operario registra cobro en contingencia (ej. EFECTIVO)
        MetodoPago metodoPagoContingencia,

        @NotBlank(message = "El motivo es obligatorio para la bitácora de auditoría")
        @Size(max = 255)
        String motivo
) {}