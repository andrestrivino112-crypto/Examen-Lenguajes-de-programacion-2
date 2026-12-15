package ec.edu.itq.parqueadero.common.exception;

import java.util.Map;

/**
 * Dato inválido que solo el Service puede detectar (depende de otra tabla), por ejemplo la placa
 * según el tipo de vehículo. Se traduce a HTTP 400 con el error en el campo, igual que Bean Validation.
 */
public class ValidacionException extends RuntimeException {

    private final String campo;

    public ValidacionException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }

    public Map<String, String> errores() {
        return Map.of(campo, getMessage());
    }
}
