package ec.edu.itq.parqueadero.security.auth;

public record LoginResponse(String token, String tipo, String username, String rol, long expiraEnSegundos) {
}
