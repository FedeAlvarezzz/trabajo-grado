package co.edu.uniquindio.parking.controller;

import co.edu.uniquindio.parking.dto.common.MensajeResponseDTO;
import co.edu.uniquindio.parking.dto.vehiculo.CapturaFallidaRequestDTO;
import co.edu.uniquindio.parking.dto.vehiculo.IngresoLPRRequestDTO;
import co.edu.uniquindio.parking.dto.vehiculo.IngresoResponseDTO;
import co.edu.uniquindio.parking.dto.vehiculo.SalidaLPRRequestDTO;
import co.edu.uniquindio.parking.dto.vehiculo.SalidaResponseDTO;
import co.edu.uniquindio.parking.service.ParqueoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Endpoints consumidos por el módulo local de visión artificial Python LPR (CU-01, CU-05, RF-04).
 */
@RestController
@RequestMapping("/api/lpr")
@RequiredArgsConstructor
public class LprController {

    private final ParqueoService parqueoService;

    @PostMapping("/ingresos")
    public ResponseEntity<IngresoResponseDTO> registrarIngreso(@Valid @RequestBody IngresoLPRRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parqueoService.registrarIngresoLpr(request));
    }

    @PostMapping("/salidas")
    public ResponseEntity<SalidaResponseDTO> registrarSalida(@Valid @RequestBody SalidaLPRRequestDTO request) {
        return ResponseEntity.ok(parqueoService.registrarSalidaLpr(request));
    }

    @PostMapping("/capturas-fallidas")
    public ResponseEntity<MensajeResponseDTO> registrarCapturaFallida(
            @Valid @RequestBody CapturaFallidaRequestDTO request) {
        parqueoService.registrarCapturaFallida(request);
        return ResponseEntity.accepted().body(new MensajeResponseDTO(
                "Captura fallida registrada y alerta enviada al Dashboard",
                LocalDateTime.now()
        ));
    }
}
