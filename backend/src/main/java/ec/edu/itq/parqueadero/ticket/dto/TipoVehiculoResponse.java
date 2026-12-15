package ec.edu.itq.parqueadero.ticket.dto;

import java.math.BigDecimal;

public record TipoVehiculoResponse(Long id, String nombre, BigDecimal tarifaHora, boolean requierePlaca) {
}
