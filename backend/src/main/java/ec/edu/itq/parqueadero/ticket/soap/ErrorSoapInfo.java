package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Detalle del SOAP Fault de la carga masiva. tipo: NO_AUTENTICADO, DEMASIADOS_INTENTOS o LOTE_INVALIDO. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "errorSoapInfo", propOrder = {"tipo", "mensaje"})
public class ErrorSoapInfo {

    private String tipo;
    private String mensaje;

    public ErrorSoapInfo() {
        // requerido por JAXB
    }

    public ErrorSoapInfo(String tipo, String mensaje) {
        this.tipo = tipo;
        this.mensaje = mensaje;
    }

    public String getTipo() { return tipo; }
    public String getMensaje() { return mensaje; }
}
