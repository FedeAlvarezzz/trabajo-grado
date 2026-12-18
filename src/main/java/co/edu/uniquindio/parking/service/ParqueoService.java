package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.ticket.ConsultaTicketResponseDTO;
import co.edu.uniquindio.parking.dto.vehiculo.*;
import co.edu.uniquindio.parking.exception.ConflictoNegocioException;
import co.edu.uniquindio.parking.exception.RecursoNoEncontradoException;
import co.edu.uniquindio.parking.exception.SalidaNoAutorizadaException;
import co.edu.uniquindio.parking.model.*;
import co.edu.uniquindio.parking.model.enums.*;
import co.edu.uniquindio.parking.repository.*;
import co.edu.uniquindio.parking.security.SecurityContextUtils;
import co.edu.uniquindio.parking.util.PlacaUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Orquesta los flujos de ingreso, consulta pública, salida, reliquidación y contingencia manual (CU-01, CU-02, CU-05, CU-06, CU-07).
 */
@Service
@RequiredArgsConstructor
public class ParqueoService {

    private final VehiculoRepository vehiculoRepository;
    private final CeldaRepository celdaRepository;
    private final TicketRepository ticketRepository;
    private final ModuloLPRRepository moduloLPRRepository;
    private final ReliquidacionRepository reliquidacionRepository;
    private final PagoRepository pagoRepository;
    private final TarifaService tarifaService;
    private final TarifaCalculadora tarifaCalculadora;
    private final AuditoriaService auditoriaService;
    private final NotificacionTiempoRealService notificacionTiempoRealService;
    private final SecurityContextUtils securityContextUtils;

    @Transactional
    public IngresoResponseDTO registrarIngresoLpr(IngresoLPRRequestDTO request) {
        String placa = request.placa();
        LocalDateTime fechaEvento = request.fechaCaptura() != null ? request.fechaCaptura() : LocalDateTime.now();

        if (ticketRepository.existsByVehiculoPlacaAndEstadoIn(placa, CeldaService.ESTADOS_TICKET_ABIERTOS)) {
            registrarEventoLpr(null, request.puntoCaptura(), TipoEventoLPR.ENTRADA, placa,
                    request.confianzaPlaca(), request.tiempoProcesamientoMs(), true, request.rutaImagen(), fechaEvento);
            auditoriaService.registrar(null, "INGRESO_LPR_DUPLICADO", "Ticket", placa,
                    "Rechazo de ingreso automático: la placa ya tiene un ticket abierto");
            notificacionTiempoRealService.notificarAlertaOperativa("PLACA_YA_ACTIVA", request.puntoCaptura(),
                    "Intento de doble ingreso detectado para placa " + placa);
            throw new ConflictoNegocioException("La placa " + placa + " ya cuenta con un ticket activo en el parqueadero");
        }

        Celda celda = celdaRepository
                .findFirstByEstadoAndTipoPermitidoOrderByCodigoAsc(EstadoCelda.LIBRE, request.tipoVehiculo())
                .orElseThrow(() -> {
                    notificacionTiempoRealService.notificarAlertaOperativa("PARQUEADERO_LLENO",
                            request.puntoCaptura(), "No hay celdas libres para " + request.tipoVehiculo());
                    auditoriaService.registrar(null, "INGRESO_SIN_CUPO", "Celda", request.tipoVehiculo().name(),
                            "Ingreso LPR rechazado por falta de celdas libres para placa " + placa);
                    return new ConflictoNegocioException(
                            "No hay celdas disponibles para vehículos tipo " + request.tipoVehiculo());
                });

        Vehiculo vehiculo = obtenerORegistrarVehiculo(placa, request.tipoVehiculo());
        Tarifa tarifa = tarifaService.obtenerEntidadActiva(request.tipoVehiculo());

        celda.setEstado(EstadoCelda.OCUPADA);
        celdaRepository.save(celda);

        Ticket ticket = Ticket.builder()
                .vehiculo(vehiculo)
                .celda(celda)
                .tarifa(tarifa)
                .origenIngreso(OrigenIngreso.LPR)
                .horaIngreso(fechaEvento)
                .estado(EstadoAcceso.ACTIVO)
                .build();
        Ticket guardado = ticketRepository.save(ticket);

        registrarEventoLpr(guardado, request.puntoCaptura(), TipoEventoLPR.ENTRADA, placa,
                request.confianzaPlaca(), request.tiempoProcesamientoMs(), true, request.rutaImagen(), fechaEvento);

        auditoriaService.registrar(null, "INGRESO_LPR", "Ticket", guardado.getIdTicket(),
                "Ingreso automático placa " + placa + " en celda " + celda.getCodigo());
        notificacionTiempoRealService.notificarCambioCelda(celda, placa);

        return mapearIngresoResponse(guardado);
    }

    @Transactional
    public void registrarCapturaFallida(CapturaFallidaRequestDTO request) {
        LocalDateTime fechaEvento = request.fechaCaptura() != null ? request.fechaCaptura() : LocalDateTime.now();

        ModuloLPR captura = registrarEventoLpr(
                null,
                request.puntoCaptura(),
                request.tipoEvento(),
                request.placaParcial(),
                request.confianzaPlaca(),
                request.tiempoProcesamientoMs(),
                false,
                request.rutaImagen(),
                fechaEvento
        );

        auditoriaService.registrar(null, "CAPTURA_LPR_FALLIDA", "ModuloLPR", captura.getIdCaptura(),
                "Lectura fallida en " + request.puntoCaptura() + " (" + request.tipoEvento() + ")");
        notificacionTiempoRealService.notificarAlertaOperativa(
                "PLACA_ILEGIBLE",
                request.puntoCaptura(),
                "Lectura LPR ilegible en " + request.tipoEvento()
                        + ". Requiere registro manual de contingencia (CU-07)."
        );
    }

    @Transactional(readOnly = true)
    public ConsultaTicketResponseDTO consultarEstadiaPorPlaca(String placaRaw) {
        String placa = normalizarYValidarPlaca(placaRaw);
        Ticket ticket = ticketRepository.findTicketAbiertoConDetalles(placa, CeldaService.ESTADOS_TICKET_ABIERTOS)
                .orElseThrow(() -> new RecursoNoEncontradoException("Vehículo no registrado o ya liquidado"));

        LocalDateTime ahora = LocalDateTime.now();
        Tarifa tarifa = ticket.getTarifa();
        long minutosTotales = Math.max(0L, Duration.between(ticket.getHoraIngreso(), ahora).toMinutes());

        BigDecimal valorEstimado;
        long fracciones;

        if (ticket.getEstado() == EstadoAcceso.PAGADO) {
            if (ticket.getHoraMaxSalida() != null && ahora.isAfter(ticket.getHoraMaxSalida())) {
                Tarifa tarifaVigente = obtenerTarifaVigenteOFallback(ticket);
                TarifaCalculadora.ResultadoCalculo excedente = tarifaCalculadora.calcular(
                        tarifaVigente, ticket.getHoraMaxSalida(), ahora, false);
                valorEstimado = excedente.valorCalculado();
                fracciones = excedente.fraccionesCobradas();
            } else {
                valorEstimado = ticket.getValorCalculado() != null ? ticket.getValorCalculado() : BigDecimal.ZERO;
                fracciones = 0L;
            }
        } else if (ticket.getEstado() == EstadoAcceso.RELIQUIDACION) {
            Reliquidacion pendiente = reliquidacionRepository
                    .findByTicketIdTicketAndEstado(ticket.getIdTicket(), EstadoReliquidacion.PENDIENTE)
                    .orElse(null);
            if (pendiente != null) {
                valorEstimado = pendiente.getMontoAdicional();
                int minFrac = Math.max(1, tarifa.getMinutosFraccion());
                fracciones = (pendiente.getMinutosExcedente() + minFrac - 1) / minFrac;
            } else {
                TarifaCalculadora.ResultadoCalculo calculo = tarifaCalculadora.calcular(
                        tarifa, ticket.getHoraIngreso(), ahora, true);
                valorEstimado = calculo.valorCalculado();
                fracciones = calculo.fraccionesCobradas();
            }
        } else {
            TarifaCalculadora.ResultadoCalculo calculo = tarifaCalculadora.calcular(
                    tarifa, ticket.getHoraIngreso(), ahora, true);
            valorEstimado = calculo.valorCalculado();
            fracciones = calculo.fraccionesCobradas();
        }

        return new ConsultaTicketResponseDTO(
                ticket.getIdTicket(),
                ticket.getVehiculo().getPlaca(),
                ticket.getVehiculo().getTipoVehiculo(),
                ticket.getCelda().getCodigo(),
                ticket.getCelda().getZona(),
                ticket.getHoraIngreso(),
                ahora,
                minutosTotales,
                fracciones,
                tarifa.getValorHora(),
                tarifa.getValorFraccion(),
                tarifa.getTarifaPlena(),
                valorEstimado,
                ticket.getEstado(),
                ticket.getHoraMaxSalida()
        );
    }

    @Transactional
    public SalidaResponseDTO registrarSalidaLpr(SalidaLPRRequestDTO request) {
        String placa = request.placa();
        LocalDateTime fechaEvento = request.fechaCaptura() != null ? request.fechaCaptura() : LocalDateTime.now();

        Ticket ticket = ticketRepository.findTicketAbiertoConDetalles(placa, CeldaService.ESTADOS_TICKET_ABIERTOS)
                .orElseThrow(() -> {
                    registrarEventoLpr(null, request.puntoCaptura(), TipoEventoLPR.SALIDA, placa,
                            request.confianzaPlaca(), request.tiempoProcesamientoMs(), true, request.rutaImagen(), fechaEvento);
                    auditoriaService.registrar(null, "SALIDA_LPR_SIN_TICKET", "Ticket", placa,
                            "Intento de salida LPR sin ticket abierto");
                    notificacionTiempoRealService.notificarAlertaOperativa("SALIDA_SIN_TICKET",
                            request.puntoCaptura(), "Placa " + placa + " sin ticket activo al salir");
                    return new RecursoNoEncontradoException("No existe un ticket abierto para la placa " + placa);
                });

        registrarEventoLpr(ticket, request.puntoCaptura(), TipoEventoLPR.SALIDA, placa,
                request.confianzaPlaca(), request.tiempoProcesamientoMs(), true, request.rutaImagen(), fechaEvento);

        if (ticket.getEstado() == EstadoAcceso.ACTIVO) {
            auditoriaService.registrar(null, "SALIDA_RECHAZADA_NO_PAGADO", "Ticket", ticket.getIdTicket(),
                    "Salida LPR bloqueada: el vehículo " + placa + " no ha pagado su estadía");
            notificacionTiempoRealService.notificarAlertaOperativa("SALIDA_NO_PAGADA",
                    request.puntoCaptura(), "Vehículo " + placa + " intentó salir sin pagar");
            return new SalidaResponseDTO(
                    ticket.getIdTicket(),
                    placa,
                    ticket.getCelda().getCodigo(),
                    false,
                    false,
                    false,
                    null,
                    ticket.getEstado(),
                    "El ticket no registra pago. El conductor debe liquidar la tarifa en la PWA."
            );
        }

        if (ticket.getEstado() == EstadoAcceso.RELIQUIDACION) {
            notificacionTiempoRealService.notificarAlertaOperativa("RELIQUIDACION_PENDIENTE",
                    request.puntoCaptura(), "Vehículo " + placa + " tiene reliquidación pendiente");
            return new SalidaResponseDTO(
                    ticket.getIdTicket(),
                    placa,
                    ticket.getCelda().getCodigo(),
                    false,
                    false,
                    true,
                    null,
                    ticket.getEstado(),
                    "Existe una reliquidación pendiente por tiempo de gracia excedido."
            );
        }

        // Estado PAGADO: validar ventana de gracia (CU-05 paso 4 / CU-06)
        if (ticket.getHoraMaxSalida() != null && fechaEvento.isAfter(ticket.getHoraMaxSalida())) {
            generarReliquidacionPorExcedente(ticket, fechaEvento, request.puntoCaptura());
            return new SalidaResponseDTO(
                    ticket.getIdTicket(),
                    placa,
                    ticket.getCelda().getCodigo(),
                    false,
                    false,
                    true,
                    null,
                    ticket.getEstado(),
                    "Tiempo de gracia excedido. Se generó una reliquidación que debe pagarse antes de salir."
            );
        }

        return finalizarSalidaAtomica(ticket, fechaEvento, null, "SALIDA_LPR_AUTORIZADA");
    }

    @Transactional
    public Object registrarContingenciaManual(RegistroContingenciaRequestDTO request) {
        Usuario operador = securityContextUtils.obtenerUsuarioActual().orElse(null);
        String placa = request.placa();
        LocalDateTime ahora = LocalDateTime.now();

        if (request.tipoEvento() == TipoEventoLPR.ENTRADA) {
            if (request.tipoVehiculo() == null) {
                throw new IllegalArgumentException("El tipo de vehículo es obligatorio para un ingreso manual");
            }
            if (ticketRepository.existsByVehiculoPlacaAndEstadoIn(placa, CeldaService.ESTADOS_TICKET_ABIERTOS)) {
                throw new ConflictoNegocioException("La placa " + placa + " ya tiene un ticket abierto");
            }

            Celda celda = resolverCeldaParaContingencia(request);
            Vehiculo vehiculo = obtenerORegistrarVehiculo(placa, request.tipoVehiculo());
            Tarifa tarifa = tarifaService.obtenerEntidadActiva(request.tipoVehiculo());

            celda.setEstado(EstadoCelda.OCUPADA);
            celdaRepository.save(celda);

            Ticket ticket = Ticket.builder()
                    .vehiculo(vehiculo)
                    .celda(celda)
                    .tarifa(tarifa)
                    .usuario(operador)
                    .origenIngreso(OrigenIngreso.MANUAL)
                    .horaIngreso(ahora)
                    .estado(EstadoAcceso.ACTIVO)
                    .observaciones("MANUAL: " + request.motivo())
                    .build();
            Ticket guardado = ticketRepository.save(ticket);

            auditoriaService.registrar(operador, "INGRESO_MANUAL", "Ticket", guardado.getIdTicket(),
                    "Ingreso manual placa " + placa + " en celda " + celda.getCodigo() + ". Motivo: " + request.motivo());
            notificacionTiempoRealService.notificarCambioCelda(celda, placa);

            return mapearIngresoResponse(guardado);
        }

        // Contingencia de SALIDA (CU-07)
        Ticket ticket = ticketRepository.findTicketAbiertoConDetalles(placa, CeldaService.ESTADOS_TICKET_ABIERTOS)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un ticket abierto para la placa " + placa));

        if (ticket.getEstado() == EstadoAcceso.ACTIVO || ticket.getEstado() == EstadoAcceso.RELIQUIDACION) {
            if (request.metodoPagoContingencia() == null) {
                throw new SalidaNoAutorizadaException(
                        "El ticket aún tiene pago pendiente. Debe pagarse en la PWA o especificar método de pago en contingencia");
            }
            registrarPagoContingencia(ticket, request.metodoPagoContingencia(), ahora, operador, request.motivo());
        } else if (ticket.getEstado() == EstadoAcceso.PAGADO
                && ticket.getHoraMaxSalida() != null
                && ahora.isAfter(ticket.getHoraMaxSalida())) {
            if (request.metodoPagoContingencia() == null) {
                generarReliquidacionPorExcedente(ticket, ahora, "CONTINGENCIA_MANUAL");
                throw new SalidaNoAutorizadaException(
                        "El tiempo de gracia expiró; se generó reliquidación o indique método de pago en contingencia");
            }
            registrarPagoContingencia(ticket, request.metodoPagoContingencia(), ahora, operador, request.motivo());
        }

        return finalizarSalidaAtomica(ticket, ahora, operador, "SALIDA_MANUAL_AUTORIZADA");
    }

    private void registrarPagoContingencia(Ticket ticket, MetodoPago metodoPago, LocalDateTime ahora,
                                           Usuario operador, String motivo) {
        Tarifa tarifa = obtenerTarifaVigenteOFallback(ticket);
        LocalDateTime desde = (ticket.getEstado() == EstadoAcceso.PAGADO && ticket.getHoraMaxSalida() != null)
                ? ticket.getHoraMaxSalida()
                : ticket.getHoraIngreso();
        boolean aplicarCortesia = ticket.getEstado() == EstadoAcceso.ACTIVO;

        BigDecimal monto = tarifaCalculadora.calcular(tarifa, desde, ahora, aplicarCortesia).valorCalculado();

        if (ticket.getEstado() == EstadoAcceso.RELIQUIDACION) {
            Reliquidacion pendiente = reliquidacionRepository
                    .findByTicketIdTicketAndEstado(ticket.getIdTicket(), EstadoReliquidacion.PENDIENTE)
                    .orElse(null);
            if (pendiente != null) {
                monto = pendiente.getMontoAdicional();
                pendiente.setEstado(EstadoReliquidacion.PAGADA);
                Pago pago = crearPagoContingencia(ticket, monto, metodoPago, ahora);
                pendiente.setPago(pago);
                reliquidacionRepository.save(pendiente);
            } else {
                crearPagoContingencia(ticket, monto, metodoPago, ahora);
            }
        } else {
            crearPagoContingencia(ticket, monto, metodoPago, ahora);
            ticket.setValorCalculado(monto);
        }

        ticket.setEstado(EstadoAcceso.PAGADO);
        ticket.setHoraMaxSalida(ahora.plusMinutes(tarifa.getMinutosGracia()));
        ticket.setObservaciones("CONTINGENCIA_PAGO: " + motivo);
        ticketRepository.save(ticket);

        auditoriaService.registrar(operador, "PAGO_CONTINGENCIA", "Ticket", ticket.getIdTicket(),
                "Pago en contingencia (" + metodoPago + ") por $" + monto + ". Motivo: " + motivo);
    }

    private Pago crearPagoContingencia(Ticket ticket, BigDecimal monto, MetodoPago metodoPago, LocalDateTime ahora) {
        Pago pago = Pago.builder()
                .ticket(ticket)
                .montoTotal(monto)
                .metodoPago(metodoPago)
                .pasarela("CONTINGENCIA_LOCAL")
                .entornoPago(EntornoPago.SANDBOX)
                .tokenPasarela("CONT-" + UUID.randomUUID())
                .codigoAutorizacion("MAN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .estado(EstadoPago.APROBADO)
                .fechaPago(ahora)
                .build();
        return pagoRepository.save(pago);
    }

    private SalidaResponseDTO finalizarSalidaAtomica(Ticket ticket, LocalDateTime fechaEgreso,
                                                     Usuario actor, String accionAuditoria) {
        Celda celda = celdaRepository.findByIdWithLock(ticket.getCelda().getIdCelda())
                .orElseThrow(() -> new RecursoNoEncontradoException("Celda asociada no encontrada"));

        ticket.setHoraEgreso(fechaEgreso);
        ticket.setEstado(EstadoAcceso.FINALIZADO);
        ticketRepository.save(ticket);

        celda.setEstado(EstadoCelda.LIBRE);
        celdaRepository.save(celda);

        String placa = ticket.getVehiculo().getPlaca();
        auditoriaService.registrar(actor, accionAuditoria, "Ticket", ticket.getIdTicket(),
                "Salida finalizada para " + placa + ", celda " + celda.getCodigo() + " liberada");
        notificacionTiempoRealService.notificarCambioCelda(celda, null);

        return new SalidaResponseDTO(
                ticket.getIdTicket(),
                placa,
                celda.getCodigo(),
                true,
                true,
                false,
                fechaEgreso,
                EstadoAcceso.FINALIZADO,
                "Salida autorizada y celda liberada correctamente."
        );
    }

    private void generarReliquidacionPorExcedente(Ticket ticket, LocalDateTime fechaEvento, String puntoCaptura) {
        Tarifa tarifaVigente = obtenerTarifaVigenteOFallback(ticket);
        long minutosVencidos = Math.max(1L, Duration.between(ticket.getHoraMaxSalida(), fechaEvento).toMinutes());

        // Garantiza al menos 1 minuto vencido al haber superado horaMaxSalida (RN-17, RN-30)
        LocalDateTime corteCalculo = ticket.getHoraMaxSalida().plusMinutes(minutosVencidos);
        TarifaCalculadora.ResultadoCalculo calculo = tarifaCalculadora.calcular(
                tarifaVigente, ticket.getHoraMaxSalida(), corteCalculo, false);

        Reliquidacion reliquidacion = Reliquidacion.builder()
                .ticket(ticket)
                .minutosExcedente((int) minutosVencidos)
                .montoAdicional(calculo.valorCalculado())
                .estado(EstadoReliquidacion.PENDIENTE)
                .fechaReliquidacion(fechaEvento)
                .build();
        reliquidacionRepository.save(reliquidacion);

        ticket.setEstado(EstadoAcceso.RELIQUIDACION);
        ticketRepository.save(ticket);

        auditoriaService.registrar(null, "RELIQUIDACION_GENERADA", "Reliquidacion",
                reliquidacion.getIdReliquidacion(),
                "Excedente de " + minutosVencidos + " min para placa " + ticket.getVehiculo().getPlaca()
                        + " ($" + calculo.valorCalculado() + ")");
        notificacionTiempoRealService.notificarAlertaOperativa("RELIQUIDACION_EXCEDENTE", puntoCaptura,
                "Placa " + ticket.getVehiculo().getPlaca() + " excedió ventana de gracia ("
                        + minutosVencidos + " min, $" + calculo.valorCalculado() + ")");
    }

    private Celda resolverCeldaParaContingencia(RegistroContingenciaRequestDTO request) {
        if (request.idCelda() != null && !request.idCelda().isBlank()) {
            Celda celda = celdaRepository.findByIdWithLock(request.idCelda())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Celda no encontrada: " + request.idCelda()));
            if (celda.getEstado() != EstadoCelda.LIBRE) {
                throw new ConflictoNegocioException("La celda " + celda.getCodigo() + " no está LIBRE");
            }
            if (celda.getTipoPermitido() != request.tipoVehiculo()) {
                throw new ConflictoNegocioException(
                        "La celda " + celda.getCodigo() + " solo permite vehículos " + celda.getTipoPermitido());
            }
            return celda;
        }
        return celdaRepository
                .findFirstByEstadoAndTipoPermitidoOrderByCodigoAsc(EstadoCelda.LIBRE, request.tipoVehiculo())
                .orElseThrow(() -> new ConflictoNegocioException(
                        "No hay celdas disponibles para vehículos tipo " + request.tipoVehiculo()));
    }

    private Vehiculo obtenerORegistrarVehiculo(String placa, TipoVehiculo tipoVehiculo) {
        return vehiculoRepository.findById(placa)
                .map(existente -> {
                    if (existente.getTipoVehiculo() != tipoVehiculo) {
                        existente.setTipoVehiculo(tipoVehiculo);
                        return vehiculoRepository.save(existente);
                    }
                    return existente;
                })
                .orElseGet(() -> vehiculoRepository.save(Vehiculo.builder()
                        .placa(placa)
                        .tipoVehiculo(tipoVehiculo)
                        .build()));
    }

    private ModuloLPR registrarEventoLpr(Ticket ticket, String puntoCaptura, TipoEventoLPR tipoEvento,
                                         String placaReconocida, BigDecimal confianzaPlaca,
                                         Integer tiempoProcesamientoMs, boolean exitosa,
                                         String rutaImagen, LocalDateTime fechaCaptura) {
        ModuloLPR evento = ModuloLPR.builder()
                .ticket(ticket)
                .puntoCaptura(puntoCaptura)
                .tipoEvento(tipoEvento)
                .placaReconocida(placaReconocida)
                .confianzaPlaca(confianzaPlaca)
                .tiempoProcesamientoMs(tiempoProcesamientoMs)
                .exitosa(exitosa)
                .rutaImagen(rutaImagen)
                .fechaCaptura(fechaCaptura)
                .build();
        return moduloLPRRepository.save(evento);
    }

    private Tarifa obtenerTarifaVigenteOFallback(Ticket ticket) {
        return tarifaService.obtenerEntidadActiva(ticket.getVehiculo().getTipoVehiculo());
    }

    private String normalizarYValidarPlaca(String placaRaw) {
        String normalizada = PlacaUtils.normalizar(placaRaw);
        if (normalizada == null || !normalizada.matches(PlacaUtils.PLACA_COLOMBIA_REGEX)) {
            throw new IllegalArgumentException("Formato de placa colombiana inválido (ej. ABC123, ABC12D o ABC12)");
        }
        return normalizada;
    }

    private IngresoResponseDTO mapearIngresoResponse(Ticket ticket) {
        return new IngresoResponseDTO(
                ticket.getIdTicket(),
                ticket.getVehiculo().getPlaca(),
                ticket.getVehiculo().getTipoVehiculo(),
                ticket.getCelda().getIdCelda(),
                ticket.getCelda().getCodigo(),
                ticket.getCelda().getZona(),
                ticket.getHoraIngreso(),
                ticket.getOrigenIngreso(),
                ticket.getEstado()
        );
    }
}
