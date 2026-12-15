package ec.edu.itq.externo.fuente;

import ec.edu.itq.externo.soap.TicketEntrada;

import java.math.BigDecimal;

/** Fábrica del tipo generado por wsimport. */
final class Tickets {

    private Tickets() {
    }

    /** Sin código: lo asigna el servidor. placa null = vehículo sin placa (bicicleta). */
    static TicketEntrada nuevo(String placa, String fechaIngreso, BigDecimal horas,
                               String estado, Long tipoVehiculoId) {
        TicketEntrada t = new TicketEntrada();
        t.setPlaca(placa == null || placa.isBlank() ? null : placa);
        t.setFechaIngreso(fechaIngreso);
        t.setHoras(horas);
        t.setEstado(estado);
        t.setTipoVehiculoId(tipoVehiculoId);
        return t;
    }
}
