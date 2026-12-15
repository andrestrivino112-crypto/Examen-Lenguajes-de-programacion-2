package ec.edu.itq.parqueadero.common.exception;

import ec.edu.itq.parqueadero.common.web.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce las excepciones de todas las capas al ApiError común.
 * Así los Controllers quedan delgados: no tienen try/catch.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Mensajes claros para las restricciones de la BD (última barrera). */
    private static final Map<String, String> MENSAJES_RESTRICCIONES = ordenado(
            "uk_ticket_codigo", "Ya existe un ticket con ese código.",
            "ux_ticket_placa_abierto", "La placa ya tiene un ticket ABIERTO (restricción de la base de datos).",
            "ck_ticket_horas", "Las horas deben estar entre 0 y 24.",
            "ck_ticket_estado", "El estado debe ser ABIERTO o CERRADO.",
            "ck_ticket_placa_segun_tipo", "La placa no corresponde al tipo de vehículo (restricción de la base de datos).",
            "ck_ticket_codigo_inmutable", "El código del ticket no se puede cambiar.",
            "ck_ticket_placa", "La placa debe tener el formato AAA-1234.",
            "ck_ticket_codigo", "El código debe tener el formato TK-000001.",
            "fk_ticket_tipo_vehiculo", "El tipo de vehículo no existe o tiene tickets asociados.");

    // ---------- 400: Bean Validation (@Valid) ----------
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacion(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> errores.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Hay campos con errores de validación.", req, errores);
    }

    // ---------- 400: el Service detecta un dato inválido (placa según el tipo de vehículo) ----------
    @ExceptionHandler(ValidacionException.class)
    public ResponseEntity<ApiError> validacionNegocio(ValidacionException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), req, ex.errores());
    }

    // ---------- 400: parámetros de la ruta (@Positive, @Pattern en @PathVariable) ----------
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> parametroInvalido(HandlerMethodValidationException ex, HttpServletRequest req) {
        String mensaje = ex.getAllErrors().stream()
                .map(e -> e.getDefaultMessage())
                .findFirst()
                .orElse("Parámetro inválido.");
        return build(HttpStatus.BAD_REQUEST, mensaje, req, Map.of());
    }

    // ---------- 400: JSON mal formado, campo desconocido, enum inválido, fecha inválida ----------
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> jsonInvalido(HttpMessageNotReadableException ex, HttpServletRequest req) {
        if (ex.getCause() instanceof UnrecognizedPropertyException up) {
            String campo = up.getPropertyName();
            String mensaje = "codigo".equals(campo)
                    ? "El código del ticket no se envía: lo genera el sistema automáticamente."
                    : "El campo '" + campo + "' no se admite en esta petición.";
            return build(HttpStatus.BAD_REQUEST, mensaje, req, Map.of(campo, mensaje));
        }
        return build(HttpStatus.BAD_REQUEST,
                "El cuerpo de la petición no es válido (revise el JSON, el estado ABIERTO/CERRADO y el formato de fecha).",
                req, Map.of());
    }

    // ---------- 429: demasiados intentos de login ----------
    @ExceptionHandler(DemasiadosIntentosException.class)
    public ResponseEntity<ApiError> demasiadosIntentos(DemasiadosIntentosException ex, HttpServletRequest req) {
        ApiError body = ApiError.of(429, "Too Many Requests", ex.getMessage(), req.getRequestURI(), Map.of());
        return ResponseEntity.status(429)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundosEspera()))
                .body(body);
    }

    // ---------- 400: /api/v1/tickets/abc ----------
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> tipoInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST,
                "El parámetro '" + ex.getName() + "' tiene un valor inválido: " + ex.getValue(), req, Map.of());
    }

    // ---------- 401: login con credenciales incorrectas ----------
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> credenciales(AuthenticationException ex, HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos.", req, Map.of());
    }

    // ---------- 404 ----------
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ApiError> noEncontrado(RecursoNoEncontradoException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> rutaNoExiste(NoResourceFoundException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, "La ruta solicitada no existe.", req, Map.of());
    }

    // ---------- 409: regla de negocio (Service) ----------
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ApiError> reglaNegocio(ReglaNegocioException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), req, Map.of());
    }

    // ---------- 409: UNIQUE / CHECK / FK de PostgreSQL (nunca 500) ----------
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integridad(DataIntegrityViolationException ex, HttpServletRequest req) {
        String detalle = String.valueOf(ex.getMostSpecificCause().getMessage());
        String mensaje = MENSAJES_RESTRICCIONES.entrySet().stream()
                .filter(e -> detalle.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("La operación viola una restricción de la base de datos.");
        log.warn("Restricción de BD violada: {}", detalle);
        return build(HttpStatus.CONFLICT, mensaje, req, Map.of());
    }

    // ---------- 500 ----------
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> inesperado(Exception ex, HttpServletRequest req) {
        // 405, 415, etc. de Spring MVC conservan su propio código HTTP
        if (ex instanceof ErrorResponse er) {
            HttpStatus status = HttpStatus.valueOf(er.getStatusCode().value());
            return build(status, ex.getMessage(), req, Map.of());
        }
        log.error("Error no controlado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor.", req, Map.of());
    }

    /** Mantiene el orden: los nombres más largos (ck_ticket_placa_segun_tipo) antes que sus prefijos. */
    private static Map<String, String> ordenado(String... pares) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put(pares[i], pares[i + 1]);
        }
        return m;
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String mensaje, HttpServletRequest req,
                                           Map<String, String> errores) {
        ApiError body = ApiError.of(status.value(), status.getReasonPhrase(), mensaje, req.getRequestURI(), errores);
        return ResponseEntity.status(status).body(body);
    }
}
