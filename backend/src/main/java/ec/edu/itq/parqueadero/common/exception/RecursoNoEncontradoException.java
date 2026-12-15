package ec.edu.itq.parqueadero.common.exception;

/** Se traduce a HTTP 404 en GlobalExceptionHandler y a SOAP Fault en la capa SOAP. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
