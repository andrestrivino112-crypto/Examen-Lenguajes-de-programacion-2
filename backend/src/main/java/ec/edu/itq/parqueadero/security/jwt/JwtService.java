package ec.edu.itq.parqueadero.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/** Emite y valida tokens JWT firmados con HMAC-SHA256. */
@Service
public class JwtService {

    private static final String CLAIM_ROL = "rol";
    /** Emisor: un token firmado para otro propósito no sirve aquí. */
    private static final String EMISOR = "parqueadero-itq";

    private final SecretKey clave;
    private final long expiracionSegundos;

    public JwtService(@Value("${app.jwt.secret}") String secretoBase64,
                      @Value("${app.jwt.expiration-minutes}") long expiracionMinutos) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.expiracionSegundos = expiracionMinutos * 60;
    }

    public String generarToken(String username, String rol) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .issuer(EMISOR)
                .subject(username)
                .claim(CLAIM_ROL, rol)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(expiracionSegundos)))
                .signWith(clave)
                .compact();
    }

    /** Devuelve los claims si la firma y la expiración son válidas; vacío en otro caso. */
    public Optional<Claims> validar(String token) {
        try {
            // verifyWith(clave) solo acepta firmas HMAC con esta clave (rechaza alg "none");
            // también se exige el emisor y se valida la expiración.
            Claims claims = Jwts.parser().verifyWith(clave).requireIssuer(EMISOR).build()
                    .parseSignedClaims(token).getPayload();
            String rol = claims.get(CLAIM_ROL, String.class);
            boolean rolValido = "ADMIN".equals(rol) || "OPERADOR".equals(rol);
            return rolValido && claims.getSubject() != null ? Optional.of(claims) : Optional.empty();
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public String rolDe(Claims claims) {
        return claims.get(CLAIM_ROL, String.class);
    }

    public long getExpiracionSegundos() {
        return expiracionSegundos;
    }
}
