package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.dto.celda.CeldaEventoWsDTO;
import co.edu.uniquindio.parking.model.Celda;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Publica eventos en tiempo real hacia el Dashboard administrativo mediante STOMP WebSockets (CU-04, RF-13).
 */
@Service
@RequiredArgsConstructor
public class NotificacionTiempoRealService {

    public static final String TOPIC_CELDAS = "/topic/celdas";
    public static final String TOPIC_ALERTAS_LPR = "/topic/alertas-lpr";

    private final SimpMessagingTemplate messagingTemplate;

    public void notificarCambioCelda(Celda celda, String placaActual) {
        CeldaEventoWsDTO evento = new CeldaEventoWsDTO(
                celda.getIdCelda(),
                celda.getCodigo(),
                celda.getEstado(),
                placaActual,
                LocalDateTime.now()
        );
        messagingTemplate.convertAndSend(TOPIC_CELDAS, evento);
    }

    public void notificarAlertaOperativa(String tipoAlerta, String puntoCaptura, String mensaje) {
        messagingTemplate.convertAndSend(TOPIC_ALERTAS_LPR, Map.of(
                "tipoAlerta", tipoAlerta,
                "puntoCaptura", puntoCaptura != null ? puntoCaptura : "SISTEMA",
                "mensaje", mensaje,
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
