package ec.edu.itq.parqueadero.ticket.mapper;

import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.dto.TicketResponse;
import ec.edu.itq.parqueadero.ticket.dto.TipoVehiculoResponse;
import ec.edu.itq.parqueadero.ticket.model.Ticket;
import ec.edu.itq.parqueadero.ticket.model.TipoVehiculo;
import org.springframework.stereotype.Component;

import java.math.RoundingMode;

/** Única responsabilidad: convertir entre entidades y DTOs (SRP). */
@Component
public class TicketMapper {

    public TicketResponse toResponse(Ticket t) {
        TipoVehiculo tipo = t.getTipoVehiculo();
        return new TicketResponse(
                t.getId(),
                t.getCodigo(),
                t.getPlaca(),
                t.getFechaIngreso(),
                t.getHoras(),
                t.getEstado(),
                tipo.getId(),
                tipo.getNombre(),
                tipo.getTarifaHora(),
                t.getHoras().multiply(tipo.getTarifaHora()).setScale(2, RoundingMode.HALF_UP));
    }

    public TipoVehiculoResponse toResponse(TipoVehiculo tipo) {
        return new TipoVehiculoResponse(tipo.getId(), tipo.getNombre(), tipo.getTarifaHora(), tipo.isRequierePlaca());
    }

    /** Copia los datos del DTO de entrada sobre la entidad (sirve para crear y para editar). El código no se copia: es de la BD. */
    public void copiar(TicketRequest req, TipoVehiculo tipo, Ticket destino) {
        destino.setPlaca(req.placa());
        destino.setFechaIngreso(req.fechaIngreso());
        destino.setHoras(req.horas());
        destino.setEstado(req.estado());
        destino.setTipoVehiculo(tipo);
    }
}
