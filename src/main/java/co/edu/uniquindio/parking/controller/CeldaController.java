package co.edu.uniquindio.parking.controller;

import co.edu.uniquindio.parking.dto.celda.CambioEstadoCeldaRequestDTO;
import co.edu.uniquindio.parking.dto.celda.CeldaOcupacionDTO;
import co.edu.uniquindio.parking.dto.celda.CeldaRequestDTO;
import co.edu.uniquindio.parking.dto.celda.OcupacionResumenResponseDTO;
import co.edu.uniquindio.parking.service.CeldaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Gestión y monitoreo de celdas para el Dashboard administrativo (CU-04, CU-11, RF-13, RF-17).
 */
@RestController
@RequestMapping("/api/celdas")
@RequiredArgsConstructor
public class CeldaController {

    private final CeldaService celdaService;

    @GetMapping("/ocupacion")
    public ResponseEntity<OcupacionResumenResponseDTO> obtenerOcupacion() {
        return ResponseEntity.ok(celdaService.obtenerResumenOcupacion());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<CeldaOcupacionDTO> crearCelda(@Valid @RequestBody CeldaRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(celdaService.crearCelda(request));
    }

    @PatchMapping("/{idCelda}/estado")
    public ResponseEntity<CeldaOcupacionDTO> cambiarEstadoManual(
            @PathVariable String idCelda,
            @Valid @RequestBody CambioEstadoCeldaRequestDTO request) {
        return ResponseEntity.ok(celdaService.cambiarEstadoManual(idCelda, request));
    }
}
