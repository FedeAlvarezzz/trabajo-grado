package co.edu.uniquindio.parking.controller;

import co.edu.uniquindio.parking.dto.vehiculo.RegistroContingenciaRequestDTO;
import co.edu.uniquindio.parking.service.ParqueoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operaciones manuales de contingencia ante fallos del módulo LPR o cámara (CU-07, RF-14).
 */
@RestController
@RequestMapping("/api/operaciones")
@RequiredArgsConstructor
public class OperacionController {

    private final ParqueoService parqueoService;

    @PostMapping("/contingencia")
    public ResponseEntity<Object> registrarContingencia(
            @Valid @RequestBody RegistroContingenciaRequestDTO request) {
        return ResponseEntity.ok(parqueoService.registrarContingenciaManual(request));
    }
}
