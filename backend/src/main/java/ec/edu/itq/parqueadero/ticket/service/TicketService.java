package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.dto.TicketResponse;

import java.util.List;

/**
 * Contrato de la capa de negocio. REST (TicketController) y SOAP (TicketSoapEndpoint)
 * dependen de esta interfaz, no de la implementación (inversión de dependencias).
 */
public interface TicketService {

    List<TicketResponse> listar();

    TicketResponse buscarPorId(Long id);

    TicketResponse buscarPorCodigo(String codigo);

    TicketResponse crear(TicketRequest request);

    TicketResponse actualizar(Long id, TicketRequest request);

    void eliminar(Long id);
}
