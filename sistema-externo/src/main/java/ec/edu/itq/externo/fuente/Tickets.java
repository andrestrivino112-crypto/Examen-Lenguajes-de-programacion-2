package ec.edu.itq.externo.fuente;

import ec.edu.itq.externo.soap.TicketEntrada;

import java.math.BigDecimal;

/** Fábrica del tipo generado por wsimport. */
final class Tickets {

    private Tickets() {
    }

    static TicketEntrada nuevo(String codigo, String placa, String fechaIngreso, BigDecimal horas,
                               String estado, Long tipoVehiculoId) {
        TicketEntrada t = new TicketEntrada();
        t.setCodigo(codigo);
        t.setPlaca(placa);
        t.setFechaIngreso(fechaIngreso);
        t.setHoras(horas);
        t.setEstado(estado);
        t.setTipoVehiculoId(tipoVehiculoId);
        return t;
    }
}
