package ec.edu.itq.parqueadero.common.exception;

/** Demasiados intentos de login fallidos seguidos: HTTP 429 con la cabecera Retry-After. */
public class DemasiadosIntentosException extends RuntimeException {

    private final long segundosEspera;

    public DemasiadosIntentosException(long segundosEspera) {
        super("Demasiados intentos fallidos. Espere " + Math.max(1, (segundosEspera + 59) / 60)
                + " minuto(s) antes de volver a intentar.");
        this.segundosEspera = segundosEspera;
    }

    public long getSegundosEspera() {
        return segundosEspera;
    }
}
