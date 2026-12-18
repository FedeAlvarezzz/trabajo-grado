package co.edu.uniquindio.parking.service;

import co.edu.uniquindio.parking.model.RegistroAuditoria;
import co.edu.uniquindio.parking.model.Usuario;
import co.edu.uniquindio.parking.repository.RegistroAuditoriaRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

/**
 * Servicio centralizado e inmutable para la bitácora de auditoría del sistema (RN-43, RN-44).
 */
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final RegistroAuditoriaRepository registroAuditoriaRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(Usuario usuario, String accion, String entidadAfectada,
                          String idRegistroAfectado, String motivo) {
        RegistroAuditoria registro = RegistroAuditoria.builder()
                .usuario(usuario)
                .accion(truncar(accion, 50))
                .entidadAfectada(truncar(entidadAfectada, 30))
                .idRegistroAfectado(truncar(idRegistroAfectado != null ? idRegistroAfectado : "N/A", 100))
                .motivo(truncar(motivo, 255))
                .fechaHora(LocalDateTime.now())
                .direccionIp(truncar(obtenerIpCliente(), 45))
                .build();
        registroAuditoriaRepository.save(registro);
    }

    private String obtenerIpCliente() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        }
        return "SISTEMA";
    }

    private String truncar(String valor, int maxLen) {
        if (valor == null) {
            return null;
        }
        return valor.length() <= maxLen ? valor : valor.substring(0, maxLen);
    }
}
