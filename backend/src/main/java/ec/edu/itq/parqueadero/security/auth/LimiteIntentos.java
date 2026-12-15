package ec.edu.itq.parqueadero.security.auth;

import ec.edu.itq.parqueadero.common.exception.DemasiadosIntentosException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Freno contra adivinar contraseñas: tras N fallos seguidos de un mismo usuario, ese usuario queda
 * bloqueado unos minutos (HTTP 429 en REST, SOAP Fault en SOAP). Un login correcto reinicia el contador.
 * Se guarda en memoria: suficiente para una sola instancia del backend.
 */
@Component
public class LimiteIntentos {

    private record Estado(int fallos, Instant bloqueadoHasta) {}

    private final ConcurrentHashMap<String, Estado> estados = new ConcurrentHashMap<>();
    private final int maximoFallos;
    private final Duration bloqueo;
    private final Clock reloj;

    @Autowired
    public LimiteIntentos(@Value("${app.login.max-intentos:5}") int maximoFallos,
                          @Value("${app.login.bloqueo-minutos:5}") long bloqueoMinutos) {
        this(maximoFallos, Duration.ofMinutes(bloqueoMinutos), Clock.systemUTC());
    }

    /** Para las pruebas: reloj fijo. */
    LimiteIntentos(int maximoFallos, Duration bloqueo, Clock reloj) {
        this.maximoFallos = maximoFallos;
        this.bloqueo = bloqueo;
        this.reloj = reloj;
    }

    /** Lanza DemasiadosIntentosException si el usuario está bloqueado. */
    public void verificar(String usuario) {
        Estado e = estados.get(clave(usuario));
        if (e != null && e.bloqueadoHasta() != null) {
            long restante = Duration.between(reloj.instant(), e.bloqueadoHasta()).toSeconds();
            if (restante > 0) {
                throw new DemasiadosIntentosException(restante);
            }
            estados.remove(clave(usuario));
        }
    }

    public void registrarFallo(String usuario) {
        estados.compute(clave(usuario), (k, e) -> {
            int fallos = (e == null || e.bloqueadoHasta() != null ? 0 : e.fallos()) + 1;
            return fallos >= maximoFallos
                    ? new Estado(fallos, reloj.instant().plus(bloqueo))
                    : new Estado(fallos, null);
        });
    }

    public void registrarExito(String usuario) {
        estados.remove(clave(usuario));
    }

    private String clave(String usuario) {
        return usuario == null ? "" : usuario.trim().toLowerCase(Locale.ROOT);
    }
}
