package ec.edu.itq.externo.fuente;

import ec.edu.itq.externo.soap.TicketEntrada;

import java.util.List;

/** De dónde salen los tickets a enviar. Nuevas fuentes (BD, Excel, API...) solo implementan esto. */
public interface FuenteTickets {

    String descripcion();

    List<TicketEntrada> leer() throws Exception;
}
