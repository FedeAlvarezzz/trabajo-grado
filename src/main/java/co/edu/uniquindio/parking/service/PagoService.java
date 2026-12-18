package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.pago.*;
import co.edu.uniquindio.parking.exception.ConflictoNegocioException;
import co.edu.uniquindio.parking.exception.PasarelaPagoException;
import co.edu.uniquindio.parking.exception.RecursoNoEncontradoException;
import co.edu.uniquindio.parking.model.Pago;
import co.edu.uniquindio.parking.model.Reliquidacion;
import co.edu.uniquindio.parking.model.Tarifa;
import co.edu.uniquindio.parking.model.Ticket;
import co.edu.uniquindio.parking.model.enums.*;
import co.edu.uniquindio.parking.repository.PagoRepository;
import co.edu.uniquindio.parking.repository.ReliquidacionRepository;
import co.edu.uniquindio.parking.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Gestión de liquidación en tiempo real y confirmación idempotente de pagos en entorno Sandbox (CU-03, CU-06, RN-22 a RN-30).
 */
@Service
@RequiredArgsConstructor
public class PagoService {

    private final TicketRepository ticketRepository;
    private final PagoRepository pagoRepository;
    private final ReliquidacionRepository reliquidacionRepository;
    private final TarifaService tarifaService;
    private final TarifaCalculadora tarifaCalculadora;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public RecalcularPagoResponseDTO recalcularMontoVigente(RecalcularPagoRequestDTO request) {
        Ticket ticket = ticketRepository.findById(request.idTicket())
                .orElseThrow(() -> new RecursoNoEncontradoException("Ticket no encontrado: " + request.idTicket()));

        LocalDateTime ahora = LocalDateTime.now();

        if (ticket.getEstado() == EstadoAcceso.FINALIZADO || ticket.getEstado() == EstadoAcceso.CANCELADO) {
            throw new ConflictoNegocioException("El ticket ya se encuentra cerrado (" + ticket.getEstado() + ")");
        }

        if (ticket.getEstado() == EstadoAcceso.RELIQUIDACION
                || (ticket.getEstado() == EstadoAcceso.PAGADO
                && ticket.getHoraMaxSalida() != null
                && ahora.isAfter(ticket.getHoraMaxSalida()))) {
            BigDecimal montoExcedente = calcularMontoExcedenteActual(ticket, ahora);
            long minExcedente = ticket.getHoraMaxSalida() != null
                    ? Math.max(1L, Duration.between(ticket.getHoraMaxSalida(), ahora).toMinutes())
                    : 0L;
            return new RecalcularPagoResponseDTO(
                    ticket.getIdTicket(),
                    ticket.getVehiculo().getPlaca(),
                    minExcedente,
                    montoExcedente,
                    true,
                    ahora
            );
        }

        if (ticket.getEstado() == EstadoAcceso.PAGADO) {
            throw new ConflictoNegocioException("El ticket ya fue pagado y está dentro de la ventana de salida");
        }

        TarifaCalculadora.ResultadoCalculo calculo = tarifaCalculadora.calcular(
                ticket.getTarifa(), ticket.getHoraIngreso(), ahora, true);

        return new RecalcularPagoResponseDTO(
                ticket.getIdTicket(),
                ticket.getVehiculo().getPlaca(),
                calculo.minutosTotales(),
                calculo.valorCalculado(),
                false,
                ahora
        );
    }

    @Transactional(noRollbackFor = PasarelaPagoException.class)
    public PagoResponseDTO confirmarPagoSandbox(ConfirmarPagoRequestDTO request) {
        validarMetodoPagoSandbox(request.metodoPago());

        // Idempotencia por tokenPasarela (CU-03 flujo 7b, RN-24)
        Pago pagoExistente = pagoRepository.findByTokenPasarela(request.tokenPasarela().trim()).orElse(null);
        if (pagoExistente != null) {
            return resolverPagoIdempotente(pagoExistente, request.idTicket());
        }

        Ticket ticket = ticketRepository.findById(request.idTicket())
                .orElseThrow(() -> new RecursoNoEncontradoException("Ticket no encontrado: " + request.idTicket()));

        LocalDateTime ahora = LocalDateTime.now();

        if (ticket.getEstado() == EstadoAcceso.PAGADO) {
            if (ticket.getHoraMaxSalida() != null && ahora.isAfter(ticket.getHoraMaxSalida())) {
                throw new ConflictoNegocioException(
                        "La ventana de salida expiró; debe confirmar una reliquidación por tiempo excedente");
            }
            return pagoRepository.findByTicketIdTicketOrderByFechaPagoDesc(ticket.getIdTicket()).stream()
                    .filter(p -> p.getEstado() == EstadoPago.APROBADO)
                    .findFirst()
                    .map(p -> mapearPagoResponse(p, ticket, true))
                    .orElseThrow(() -> new ConflictoNegocioException("El ticket ya se encuentra pagado"));
        }

        if (ticket.getEstado() != EstadoAcceso.ACTIVO) {
            throw new ConflictoNegocioException(
                    "El ticket en estado " + ticket.getEstado() + " no admite pago estándar");
        }

        Tarifa tarifa = ticket.getTarifa();
        BigDecimal monto = tarifaCalculadora.calcular(tarifa, ticket.getHoraIngreso(), ahora, true).valorCalculado();

        if (Boolean.TRUE.equals(request.simularRechazo())) {
            Pago rechazado = Pago.builder()
                    .ticket(ticket)
                    .montoTotal(monto)
                    .metodoPago(request.metodoPago())
                    .pasarela(request.pasarela().trim().toUpperCase())
                    .entornoPago(EntornoPago.SANDBOX)
                    .tokenPasarela(request.tokenPasarela().trim())
                    .estado(EstadoPago.RECHAZADO)
                    .fechaPago(ahora)
                    .build();
            pagoRepository.save(rechazado);
            auditoriaService.registrar(null, "PAGO_SANDBOX_RECHAZADO", "Ticket", ticket.getIdTicket(),
                    "Transacción rechazada en Sandbox para placa " + ticket.getVehiculo().getPlaca());
            throw new PasarelaPagoException("La pasarela Sandbox rechazó la transacción. Puede reintentar el pago");
        }

        LocalDateTime horaMaxSalida = ahora.plusMinutes(tarifa.getMinutosGracia());
        Pago aprobado = Pago.builder()
                .ticket(ticket)
                .montoTotal(monto)
                .metodoPago(request.metodoPago())
                .pasarela(request.pasarela().trim().toUpperCase())
                .entornoPago(EntornoPago.SANDBOX)
                .tokenPasarela(request.tokenPasarela().trim())
                .codigoAutorizacion(generarCodigoAutorizacion())
                .estado(EstadoPago.APROBADO)
                .fechaPago(ahora)
                .build();
        Pago guardado = pagoRepository.save(aprobado);

        ticket.setValorCalculado(monto);
        ticket.setEstado(EstadoAcceso.PAGADO);
        ticket.setHoraMaxSalida(horaMaxSalida);
        ticketRepository.save(ticket);

        auditoriaService.registrar(null, "PAGO_SANDBOX_APROBADO", "Pago", guardado.getIdPago(),
                "Pago aprobado en Sandbox para placa " + ticket.getVehiculo().getPlaca() + " por $" + monto);

        return mapearPagoResponse(guardado, ticket, true);
    }

    @Transactional(noRollbackFor = PasarelaPagoException.class)
    public PagoResponseDTO confirmarReliquidacionSandbox(ConfirmarReliquidacionRequestDTO request) {
        validarMetodoPagoSandbox(request.metodoPago());

        Pago pagoExistente = pagoRepository.findByTokenPasarela(request.tokenPasarela().trim()).orElse(null);
        if (pagoExistente != null) {
            return resolverPagoIdempotente(pagoExistente, request.idTicket());
        }

        Ticket ticket = ticketRepository.findById(request.idTicket())
                .orElseThrow(() -> new RecursoNoEncontradoException("Ticket no encontrado: " + request.idTicket()));

        Reliquidacion reliquidacion = reliquidacionRepository.findById(request.idReliquidacion())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Reliquidación no encontrada: " + request.idReliquidacion()));

        if (!reliquidacion.getTicket().getIdTicket().equals(ticket.getIdTicket())) {
            throw new ConflictoNegocioException("La reliquidación no pertenece al ticket indicado");
        }

        if (reliquidacion.getEstado() == EstadoReliquidacion.PAGADA && reliquidacion.getPago() != null) {
            return mapearPagoResponse(reliquidacion.getPago(), ticket, ticket.getEstado() == EstadoAcceso.PAGADO);
        }

        LocalDateTime ahora = LocalDateTime.now();
        BigDecimal monto = reliquidacion.getMontoAdicional();

        if (Boolean.TRUE.equals(request.simularRechazo())) {
            Pago rechazado = Pago.builder()
                    .ticket(ticket)
                    .montoTotal(monto)
                    .metodoPago(request.metodoPago())
                    .pasarela(request.pasarela().trim().toUpperCase())
                    .entornoPago(EntornoPago.SANDBOX)
                    .tokenPasarela(request.tokenPasarela().trim())
                    .estado(EstadoPago.RECHAZADO)
                    .fechaPago(ahora)
                    .build();
            pagoRepository.save(rechazado);
            auditoriaService.registrar(null, "RELIQUIDACION_RECHAZADA", "Reliquidacion",
                    reliquidacion.getIdReliquidacion(), "Pago de reliquidación rechazado en Sandbox");
            throw new PasarelaPagoException("La pasarela Sandbox rechazó el pago de la reliquidación");
        }

        Tarifa tarifaVigente = tarifaService.obtenerEntidadActiva(ticket.getVehiculo().getTipoVehiculo());
        LocalDateTime nuevaHoraMaxSalida = ahora.plusMinutes(tarifaVigente.getMinutosGracia());

        Pago aprobado = Pago.builder()
                .ticket(ticket)
                .montoTotal(monto)
                .metodoPago(request.metodoPago())
                .pasarela(request.pasarela().trim().toUpperCase())
                .entornoPago(EntornoPago.SANDBOX)
                .tokenPasarela(request.tokenPasarela().trim())
                .codigoAutorizacion(generarCodigoAutorizacion())
                .estado(EstadoPago.APROBADO)
                .fechaPago(ahora)
                .build();
        Pago guardado = pagoRepository.save(aprobado);

        reliquidacion.setPago(guardado);
        reliquidacion.setEstado(EstadoReliquidacion.PAGADA);
        reliquidacionRepository.save(reliquidacion);

        ticket.setEstado(EstadoAcceso.PAGADO);
        ticket.setHoraMaxSalida(nuevaHoraMaxSalida);
        ticketRepository.save(ticket);

        auditoriaService.registrar(null, "RELIQUIDACION_PAGADA", "Reliquidacion",
                reliquidacion.getIdReliquidacion(),
                "Reliquidación pagada en Sandbox para placa " + ticket.getVehiculo().getPlaca() + " por $" + monto);

        return mapearPagoResponse(guardado, ticket, true);
    }

    private BigDecimal calcularMontoExcedenteActual(Ticket ticket, LocalDateTime ahora) {
        Reliquidacion pendiente = reliquidacionRepository
                .findByTicketIdTicketAndEstado(ticket.getIdTicket(), EstadoReliquidacion.PENDIENTE)
                .orElse(null);
        if (pendiente != null) {
            return pendiente.getMontoAdicional();
        }
        Tarifa tarifaVigente = tarifaService.obtenerEntidadActiva(ticket.getVehiculo().getTipoVehiculo());
        LocalDateTime base = ticket.getHoraMaxSalida() != null ? ticket.getHoraMaxSalida() : ticket.getHoraIngreso();
        long minExcedidos = Math.max(1L, Duration.between(base, ahora).toMinutes());
        return tarifaCalculadora.calcular(tarifaVigente, base, base.plusMinutes(minExcedidos), false)
                .valorCalculado();
    }

    private PagoResponseDTO resolverPagoIdempotente(Pago existente, String idTicketSolicitado) {
        if (!existente.getTicket().getIdTicket().equals(idTicketSolicitado)) {
            throw new ConflictoNegocioException("El token de pasarela ya fue utilizado en otro ticket");
        }
        if (existente.getEstado() != EstadoPago.APROBADO) {
            throw new ConflictoNegocioException(
                    "El token de pasarela corresponde a un intento previo en estado " + existente.getEstado());
        }
        Ticket ticket = existente.getTicket();
        boolean salidaHabilitada = ticket.getEstado() == EstadoAcceso.PAGADO
                || ticket.getEstado() == EstadoAcceso.FINALIZADO;
        return mapearPagoResponse(existente, ticket, salidaHabilitada);
    }

    private void validarMetodoPagoSandbox(MetodoPago metodoPago) {
        if (metodoPago == MetodoPago.EFECTIVO) {
            throw new ConflictoNegocioException(
                    "El entorno Sandbox solo procesa medios electrónicos (PSE, TARJETA o TRANSFERENCIA)");
        }
    }

    private String generarCodigoAutorizacion() {
        return "SBX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private PagoResponseDTO mapearPagoResponse(Pago pago, Ticket ticket, boolean salidaHabilitada) {
        return new PagoResponseDTO(
                pago.getIdPago(),
                ticket.getIdTicket(),
                ticket.getVehiculo().getPlaca(),
                pago.getMontoTotal(),
                pago.getMetodoPago(),
                pago.getPasarela(),
                pago.getEntornoPago(),
                pago.getTokenPasarela(),
                pago.getCodigoAutorizacion(),
                pago.getEstado(),
                pago.getFechaPago(),
                ticket.getHoraMaxSalida(),
                salidaHabilitada
        );
    }
}
