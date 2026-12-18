package co.edu.uniquindio.parking.controller;

import co.edu.uniquindio.parking.dto.reporte.ReporteResponseDTO;
import co.edu.uniquindio.parking.dto.reporte.TipoReporte;
import co.edu.uniquindio.parking.service.ReporteService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Generación de reportes consolidados de ingresos, ocupación, métricas LPR y auditoría (CU-10, RF-16).
 */
@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteService reporteService;

    @GetMapping
    public ResponseEntity<ReporteResponseDTO> generarReporte(
            @RequestParam TipoReporte tipo,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return ResponseEntity.ok(reporteService.generarReporte(tipo, desde, hasta));
    }
}
