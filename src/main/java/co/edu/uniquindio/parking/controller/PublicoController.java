package co.edu.uniquindio.parking.controller;

import co.edu.uniquindio.parking.dto.pago.ConfirmarPagoRequestDTO;
import co.edu.uniquindio.parking.dto.pago.ConfirmarReliquidacionRequestDTO;
import co.edu.uniquindio.parking.dto.pago.PagoResponseDTO;
import co.edu.uniquindio.parking.dto.pago.RecalcularPagoRequestDTO;
import co.edu.uniquindio.parking.dto.pago.RecalcularPagoResponseDTO;
import co.edu.uniquindio.parking.dto.ticket.ConsultaTicketResponseDTO;
import co.edu.uniquindio.parking.service.PagoService;
import co.edu.uniquindio.parking.service.ParqueoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints públicos sin autenticación para la PWA del conductor (CU-02, CU-03, CU-06, RF-09, RF-19 a RF-21).
 */
@RestController
@RequestMapping("/api/publico")
@RequiredArgsConstructor
public class PublicoController {

    private final ParqueoService parqueoService;
    private final PagoService pagoService;

    @GetMapping("/estadia/{placa}")
    public ResponseEntity<ConsultaTicketResponseDTO> consultarEstadia(@PathVariable String placa) {
        return ResponseEntity.ok(parqueoService.consultarEstadiaPorPlaca(placa));
    }

    @PostMapping("/pagos/recalcular")
    public ResponseEntity<RecalcularPagoResponseDTO> recalcularPago(
            @Valid @RequestBody RecalcularPagoRequestDTO request) {
        return ResponseEntity.ok(pagoService.recalcularMontoVigente(request));
    }

    @PostMapping("/pagos/confirmar")
    public ResponseEntity<PagoResponseDTO> confirmarPago(@Valid @RequestBody ConfirmarPagoRequestDTO request) {
        return ResponseEntity.ok(pagoService.confirmarPagoSandbox(request));
    }

    @PostMapping("/pagos/reliquidar")
    public ResponseEntity<PagoResponseDTO> confirmarReliquidacion(
            @Valid @RequestBody ConfirmarReliquidacionRequestDTO request) {
        return ResponseEntity.ok(pagoService.confirmarReliquidacionSandbox(request));
    }
}
