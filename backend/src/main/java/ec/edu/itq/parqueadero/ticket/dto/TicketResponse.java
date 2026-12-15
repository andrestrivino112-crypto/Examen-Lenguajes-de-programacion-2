package ec.edu.itq.parqueadero.ticket.dto;

import ec.edu.itq.parqueadero.ticket.model.EstadoTicket;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** DTO de salida: incluye el nombre del tipo de vehículo (RF2) y el valor a pagar calculado. */
public record TicketResponse(
        Long id,
        String codigo,
        String placa,
        LocalDateTime fechaIngreso,
        BigDecimal horas,
        EstadoTicket estado,
        Long tipoVehiculoId,
        String tipoVehiculoNombre,
        BigDecimal tarifaHora,
        BigDecimal valorPagar) {
}
