package ec.edu.itq.parqueadero.security.auth;

public interface AuthService {

    /** Valida credenciales y emite un JWT. Lanza AuthenticationException si no son válidas. */
    LoginResponse login(LoginRequest request);
}
