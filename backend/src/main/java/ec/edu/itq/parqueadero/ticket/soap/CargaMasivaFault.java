package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.ws.WebFault;

/** SOAP Fault cuando todo el lote se rechaza: sin autenticación o lote vacío o demasiado grande. */
@WebFault(name = "CargaMasivaFault", targetNamespace = TicketSoapEndpoint.NAMESPACE)
public class CargaMasivaFault extends Exception {

    private final transient ErrorSoapInfo faultInfo;

    public CargaMasivaFault(String message, ErrorSoapInfo faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public CargaMasivaFault(String message, ErrorSoapInfo faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public ErrorSoapInfo getFaultInfo() {
        return faultInfo;
    }
}
