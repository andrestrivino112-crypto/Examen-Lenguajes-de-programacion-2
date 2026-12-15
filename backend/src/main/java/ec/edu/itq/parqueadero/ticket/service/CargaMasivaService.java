package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.ticket.dto.ResultadoCarga;
import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;

/** Registra tickets que llegan en lote desde un sistema externo (SOAP). */
public interface CargaMasivaService {

    /** Máximo de tickets por petición, para no saturar el servidor. */
    int MAXIMO_POR_LOTE = 1000;

    /**
     * Valida y registra un ticket del lote. Nunca lanza excepción: si el ticket no cumple
     * una validación o la regla de negocio, devuelve un resultado "rechazado" con el motivo.
     */
    ResultadoCarga registrar(int indice, TicketRequest request);
}
