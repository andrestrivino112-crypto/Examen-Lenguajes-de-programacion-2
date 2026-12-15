package ec.edu.itq.parqueadero.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Formato único de error que devuelve toda la API (400, 401, 403, 404, 409, 500).
 * "errores" solo aparece en los 400 de validación: campo -> mensaje.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> errores) {

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(OffsetDateTime.now(), status, error, message, path, Map.of());
    }

    public static ApiError of(int status, String error, String message, String path, Map<String, String> errores) {
        return new ApiError(OffsetDateTime.now(), status, error, message, path, errores);
    }
}
