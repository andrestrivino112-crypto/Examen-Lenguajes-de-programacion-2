package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.ws.WebFault;

/** Excepción de servicio: JAX-WS la convierte en un SOAP Fault con TicketFaultInfo como detalle. */
@WebFault(name = "TicketNoEncontradoFault", targetNamespace = TicketSoapEndpoint.NAMESPACE)
public class TicketNoEncontradoFault extends Exception {

    private final transient TicketFaultInfo faultInfo;

    public TicketNoEncontradoFault(String message, TicketFaultInfo faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public TicketNoEncontradoFault(String message, TicketFaultInfo faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public TicketFaultInfo getFaultInfo() {
        return faultInfo;
    }
}
