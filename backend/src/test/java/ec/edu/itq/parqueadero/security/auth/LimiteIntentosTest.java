package ec.edu.itq.parqueadero.security.auth;

import ec.edu.itq.parqueadero.common.exception.DemasiadosIntentosException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimiteIntentosTest {

    private static Clock en(long segundos) {
        return Clock.fixed(Instant.ofEpochSecond(1_000_000 + segundos), ZoneOffset.UTC);
    }

    @Test
    void bloqueaTrasTresFallosYDesbloqueaAlTerminarElTiempo() {
        LimiteIntentos limite = new LimiteIntentos(3, Duration.ofMinutes(5), en(0));
        limite.registrarFallo("admin");
        limite.registrarFallo("ADMIN ");   // mismo usuario aunque cambie mayúsculas o espacios
        assertThatCode(() -> limite.verificar("admin")).doesNotThrowAnyException();
        limite.registrarFallo("admin");
        assertThatThrownBy(() -> limite.verificar("admin")).isInstanceOf(DemasiadosIntentosException.class);

        LimiteIntentos despues = new LimiteIntentos(3, Duration.ofMinutes(5), en(301));
        despues.registrarFallo("x");
        assertThatCode(() -> despues.verificar("admin")).doesNotThrowAnyException();
    }

    @Test
    void unLoginCorrectoReiniciaElContador() {
        LimiteIntentos limite = new LimiteIntentos(2, Duration.ofMinutes(5), en(0));
        limite.registrarFallo("operador");
        limite.registrarExito("operador");
        limite.registrarFallo("operador");
        assertThatCode(() -> limite.verificar("operador")).doesNotThrowAnyException();
    }
}
