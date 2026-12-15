package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Respuesta del login SOAP: el mismo token JWT (JWS firmado) que entrega POST /api/v1/auth/login. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "sesion", propOrder = {"token", "tipo", "usuario", "rol", "expiraEnSegundos"})
public class SesionSoap {

    private String token;
    private String tipo;
    private String usuario;
    private String rol;
    private long expiraEnSegundos;

    public SesionSoap() {
        // requerido por JAXB
    }

    public SesionSoap(String token, String tipo, String usuario, String rol, long expiraEnSegundos) {
        this.token = token;
        this.tipo = tipo;
        this.usuario = usuario;
        this.rol = rol;
        this.expiraEnSegundos = expiraEnSegundos;
    }

    public String getToken() { return token; }
    public String getTipo() { return tipo; }
    public String getUsuario() { return usuario; }
    public String getRol() { return rol; }
    public long getExpiraEnSegundos() { return expiraEnSegundos; }
}
