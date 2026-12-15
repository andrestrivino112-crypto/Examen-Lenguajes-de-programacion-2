package ec.edu.itq.parqueadero.security.soap;

import ec.edu.itq.parqueadero.security.auth.LimiteIntentos;
import ec.edu.itq.parqueadero.security.jwt.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Autentica las operaciones SOAP de escritura leyendo la cabecera HTTP "Authorization".
 * Acepta las dos formas habituales de un sistema externo:
 *  - Basic usuario:clave  (se verifica contra la tabla usuario con BCrypt)
 *  - Bearer <JWT>         (el mismo token que entrega /api/v1/auth/login)
 */
@Component
public class SoapAutenticador {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LimiteIntentos limiteIntentos;

    public SoapAutenticador(AuthenticationManager authenticationManager, JwtService jwtService,
                            LimiteIntentos limiteIntentos) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.limiteIntentos = limiteIntentos;
    }

    /**
     * Devuelve el usuario autenticado o lanza BadCredentialsException.
     * Con Basic aplica el mismo límite de intentos que el login REST (DemasiadosIntentosException).
     */
    public String autenticar(Map<String, List<String>> cabeceras) {
        String auth = cabecera(cabeceras, "Authorization");
        if (auth == null) {
            throw new BadCredentialsException("Falta la cabecera Authorization (Basic o Bearer).");
        }
        if (auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return jwtService.validar(auth.substring(7).trim())
                    .map(claims -> claims.getSubject())
                    .orElseThrow(() -> new BadCredentialsException("Token JWT inválido o expirado."));
        }
        if (auth.regionMatches(true, 0, "Basic ", 0, 6)) {
            String decodificado;
            try {
                decodificado = new String(Base64.getDecoder().decode(auth.substring(6).trim()), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                throw new BadCredentialsException("Cabecera Basic mal formada.");
            }
            int separador = decodificado.indexOf(':');
            if (separador <= 0) {
                throw new BadCredentialsException("Cabecera Basic mal formada.");
            }
            String usuario = decodificado.substring(0, separador);
            limiteIntentos.verificar(usuario);
            try {
                String nombre = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                        usuario, decodificado.substring(separador + 1))).getName();
                limiteIntentos.registrarExito(usuario);
                return nombre;
            } catch (AuthenticationException e) {
                limiteIntentos.registrarFallo(usuario);
                throw new BadCredentialsException("Usuario o contraseña incorrectos.");
            }
        }
        throw new BadCredentialsException("Esquema de autenticación no soportado.");
    }

    private String cabecera(Map<String, List<String>> cabeceras, String nombre) {
        if (cabeceras == null) return null;
        return cabeceras.entrySet().stream()
                .filter(e -> e.getKey() != null && e.getKey().equalsIgnoreCase(nombre))
                .flatMap(e -> e.getValue().stream())
                .findFirst()
                .orElse(null);
    }
}
