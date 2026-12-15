package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Detalle que viaja dentro del <detail> del SOAP Fault. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ticketFaultInfo", propOrder = {"codigo", "mensaje"})
public class TicketFaultInfo {

    private String codigo;
    private String mensaje;

    public TicketFaultInfo() {
        // requerido por JAXB
    }

    public TicketFaultInfo(String codigo, String mensaje) {
        this.codigo = codigo;
        this.mensaje = mensaje;
    }

    public String getCodigo() { return codigo; }
    public String getMensaje() { return mensaje; }
}
