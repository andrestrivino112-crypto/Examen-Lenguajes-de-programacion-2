package ec.edu.itq.parqueadero.common.exception;

/** Violación de una regla de negocio o de unicidad: se traduce a HTTP 409 Conflict. */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
