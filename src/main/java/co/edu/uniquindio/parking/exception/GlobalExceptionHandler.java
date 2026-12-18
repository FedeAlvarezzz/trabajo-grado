package co.edu.uniquindio.parking.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            RecursoNoEncontradoException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI(), null);
    }

    @ExceptionHandler(ConflictoNegocioException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(
            ConflictoNegocioException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request.getRequestURI(), null);
    }

    @ExceptionHandler(SalidaNoAutorizadaException.class)
    public ResponseEntity<ApiErrorResponse> handlePaymentRequired(
            SalidaNoAutorizadaException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.PAYMENT_REQUIRED, ex.getMessage(), request.getRequestURI(), null);
    }

    @ExceptionHandler(PasarelaPagoException.class)
    public ResponseEntity<ApiErrorResponse> handlePaymentGateway(
            PasarelaPagoException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_GATEWAY, ex.getMessage(), request.getRequestURI(), null);
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(
            CredencialesInvalidasException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.UNAUTHORIZED, ex.getMessage(), request.getRequestURI(), null);
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<ApiErrorResponse> handleForbidden(
            AccesoDenegadoException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage(), request.getRequestURI(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errores.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Error de validación en los datos enviados",
                request.getRequestURI(),
                errores
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                errores.put(violation.getPropertyPath().toString(), violation.getMessage())
        );
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Error de validación en los parámetros de la solicitud",
                request.getRequestURI(),
                errores
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String tipoEsperado = (ex.getRequiredType() != null) ? ex.getRequiredType().getSimpleName() : "válido";
        String mensaje = String.format(
                "El parámetro '%s' tiene un valor inválido; se esperaba tipo %s",
                ex.getName(), tipoEsperado
        );
        return buildResponse(HttpStatus.BAD_REQUEST, mensaje, request.getRequestURI(), null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParam(
            MissingServletRequestParameterException ex, HttpServletRequest request) {
        String mensaje = String.format("Falta el parámetro obligatorio '%s'", ex.getParameterName());
        return buildResponse(HttpStatus.BAD_REQUEST, mensaje, request.getRequestURI(), null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableJson(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "JSON mal formado o valor inválido para un campo enumerado o de fecha",
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI(), null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        String detalle = (ex.getMostSpecificCause() != null && ex.getMostSpecificCause().getMessage() != null)
                ? ex.getMostSpecificCause().getMessage()
                : "";
        log.warn("Violación de integridad en {}: {}", request.getRequestURI(), detalle);
        return buildResponse(
                HttpStatus.CONFLICT,
                resolverMensajeIntegridad(detalle.toLowerCase()),
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handlePessimisticLock(
            PessimisticLockingFailureException ex, HttpServletRequest request) {
        log.warn("Conflicto de bloqueo concurrente en {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(
                HttpStatus.CONFLICT,
                "El recurso está siendo actualizado por otra operación concurrente; reintente en un momento",
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneric(
            Exception ex, HttpServletRequest request) {
        log.error("Error interno no controlado en {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno inesperado en el servidor",
                request.getRequestURI(),
                null
        );
    }

    private String resolverMensajeIntegridad(String detalleLower) {
        if (detalleLower.contains("uq_vehiculo_ticket_abierto")) {
            return "El vehículo ya cuenta con un ticket abierto en el parqueadero";
        }
        if (detalleLower.contains("uq_celda_ticket_abierto")) {
            return "La celda seleccionada ya se encuentra asignada a otro ticket abierto";
        }
        if (detalleLower.contains("uq_tarifa_activa_por_tipo")) {
            return "Ya existe una tarifa activa registrada para este tipo de vehículo";
        }
        if (detalleLower.contains("uq_reliquidacion_pendiente_por_ticket")) {
            return "El ticket ya tiene una reliquidación pendiente de pago";
        }
        if (detalleLower.contains("token_pasarela")) {
            return "El token de la transacción ya fue procesado anteriormente";
        }
        if (detalleLower.contains("username")) {
            return "El nombre de usuario ya está registrado";
        }
        if (detalleLower.contains("correo")) {
            return "El correo electrónico ya está registrado";
        }
        if (detalleLower.contains("codigo")) {
            return "El código de la celda ya existe";
        }
        return "Conflicto de integridad en base de datos (registro duplicado o restricción violada)";
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status, String message, String path, Map<String, String> validationErrors) {
        ApiErrorResponse body = new ApiErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                validationErrors
        );
        return ResponseEntity.status(status).body(body);
    }
}