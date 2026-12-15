package ec.edu.itq.parqueadero.ticket.dto;

/** Resultado de un ticket dentro de una carga masiva: registrado (con id y código generado) o rechazado (con motivo). */
public record ResultadoCarga(int indice, String codigo, String placa, boolean registrado, Long id, String error) {

    public static ResultadoCarga ok(int indice, TicketResponse t) {
        return new ResultadoCarga(indice, t.codigo(), t.placa(), true, t.id(), null);
    }

    /** Un ticket rechazado no tiene código: el código solo existe cuando la BD guarda el ticket. */
    public static ResultadoCarga rechazado(int indice, String placa, String error) {
        return new ResultadoCarga(indice, null, placa, false, null, error);
    }
}
