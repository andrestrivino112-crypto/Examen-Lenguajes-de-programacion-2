package ec.edu.itq.parqueadero.ticket.soap;

import ec.edu.itq.parqueadero.common.exception.RecursoNoEncontradoException;
import ec.edu.itq.parqueadero.ticket.dto.TicketResponse;
import ec.edu.itq.parqueadero.ticket.service.TicketService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import org.springframework.stereotype.Component;

/**
 * Servicio SOAP (JAX-WS). Es otra puerta de entrada de la capa de presentación:
 * llama al MISMO TicketService que usa el REST, por eso no duplica lógica.
 * WSDL: http://localhost:8081/ws/tickets?wsdl
 */
@Component
@WebService(
        name = "TicketSoapPort",
        serviceName = "TicketSoapService",
        portName = "TicketSoapPort",
        targetNamespace = TicketSoapEndpoint.NAMESPACE)
public class TicketSoapEndpoint {

    public static final String NAMESPACE = "http://parqueadero.itq.edu.ec/soap";

    private final TicketService ticketService;

    public TicketSoapEndpoint(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @WebMethod(operationName = "consultarTicketPorCodigo")
    @WebResult(name = "ticket")
    public TicketSoap consultarTicketPorCodigo(@WebParam(name = "codigo") String codigo)
            throws TicketNoEncontradoFault {
        try {
            return toSoap(ticketService.buscarPorCodigo(codigo));
        } catch (RecursoNoEncontradoException e) {
            throw new TicketNoEncontradoFault(e.getMessage(), new TicketFaultInfo(codigo, e.getMessage()));
        }
    }

    private TicketSoap toSoap(TicketResponse t) {
        return new TicketSoap(t.id(), t.codigo(), t.placa(), t.fechaIngreso().toString(), t.horas(),
                t.estado().name(), t.tipoVehiculoNombre(), t.tarifaHora(), t.valorPagar());
    }
}
