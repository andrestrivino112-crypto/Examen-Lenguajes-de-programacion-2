package ec.edu.itq.parqueadero.security.auth;

import ec.edu.itq.parqueadero.security.jwt.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LimiteIntentos limiteIntentos;

    public AuthServiceImpl(AuthenticationManager authenticationManager, JwtService jwtService,
                           LimiteIntentos limiteIntentos) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.limiteIntentos = limiteIntentos;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        String usuario = request.username().trim();
        limiteIntentos.verificar(usuario);   // 429 si está bloqueado por intentos fallidos

        // Compara la contraseña con el hash BCrypt; si falla lanza BadCredentialsException (401)
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(usuario, request.password()));
        } catch (AuthenticationException e) {
            limiteIntentos.registrarFallo(usuario);
            throw e;
        }
        limiteIntentos.registrarExito(usuario);

        String rol = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        String token = jwtService.generarToken(auth.getName(), rol);
        return new LoginResponse(token, "Bearer", auth.getName(), rol, jwtService.getExpiracionSegundos());
    }
}
