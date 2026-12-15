package ec.edu.itq.parqueadero.ticket.dto;

import ec.edu.itq.parqueadero.ticket.model.EstadoTicket;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** DTO de entrada (POST y PUT). Primera barrera: Bean Validation con @Valid en el Controller. */
public record TicketRequest(

        @NotBlank(message = "El código es obligatorio")
        @Pattern(regexp = "^TK-\\d{4}$", message = "El código debe tener el formato TK-0001")
        String codigo,

        @NotBlank(message = "La placa es obligatoria")
        @Pattern(regexp = "^[A-Z]{3}-\\d{4}$", message = "La placa debe tener el formato AAA-1234 (mayúsculas)")
        String placa,

        @NotNull(message = "La fecha de ingreso es obligatoria")
        @PastOrPresent(message = "La fecha de ingreso no puede ser futura")
        LocalDateTime fechaIngreso,

        @NotNull(message = "Las horas son obligatorias")
        @DecimalMin(value = "0.00", message = "Las horas no pueden ser negativas")
        @DecimalMax(value = "24.00", message = "Las horas no pueden superar 24")
        @Digits(integer = 2, fraction = 2, message = "Las horas admiten máximo 2 decimales")
        BigDecimal horas,

        @NotNull(message = "El estado es obligatorio (ABIERTO o CERRADO)")
        EstadoTicket estado,

        @NotNull(message = "El tipo de vehículo es obligatorio")
        @Positive(message = "El tipo de vehículo no es válido")
        Long tipoVehiculoId) {
}
