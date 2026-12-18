package co.edu.uniquindio.parking.controller;

import co.edu.uniquindio.parking.dto.tarifa.TarifaRequestDTO;
import co.edu.uniquindio.parking.dto.tarifa.TarifaResponseDTO;
import co.edu.uniquindio.parking.model.enums.TipoVehiculo;
import co.edu.uniquindio.parking.service.TarifaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Consulta y configuración de tarifas vigentes e históricas (CU-09, RF-15).
 */
@RestController
@RequestMapping("/api/tarifas")
@RequiredArgsConstructor
public class TarifaController {

    private final TarifaService tarifaService;

    @GetMapping
    public ResponseEntity<List<TarifaResponseDTO>> listarActivas() {
        return ResponseEntity.ok(tarifaService.listarActivas());
    }

    @GetMapping("/historial/{tipoVehiculo}")
    public ResponseEntity<List<TarifaResponseDTO>> listarHistorial(@PathVariable TipoVehiculo tipoVehiculo) {
        return ResponseEntity.ok(tarifaService.listarHistorialPorTipo(tipoVehiculo));
    }

    @PostMapping
    public ResponseEntity<TarifaResponseDTO> configurarTarifa(@Valid @RequestBody TarifaRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tarifaService.configurarTarifa(request));
    }
}
