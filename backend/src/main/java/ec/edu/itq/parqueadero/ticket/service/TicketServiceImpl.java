package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.common.exception.RecursoNoEncontradoException;
import ec.edu.itq.parqueadero.common.exception.ReglaNegocioException;
import ec.edu.itq.parqueadero.common.exception.ValidacionException;
import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.dto.TicketResponse;
import ec.edu.itq.parqueadero.ticket.mapper.TicketMapper;
import ec.edu.itq.parqueadero.ticket.model.EstadoTicket;
import ec.edu.itq.parqueadero.ticket.model.Ticket;
import ec.edu.itq.parqueadero.ticket.model.TipoVehiculo;
import ec.edu.itq.parqueadero.ticket.repository.TicketRepository;
import ec.edu.itq.parqueadero.ticket.repository.TipoVehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Capa de negocio. Aquí viven las reglas del tema:
 *  - "Una misma placa no puede tener dos tickets en estado ABIERTO al mismo tiempo" -> 409.
 *  - La placa depende del tipo de vehículo: obligatoria si el tipo la requiere y prohibida
 *    si no la lleva (bicicleta) -> 400 en el campo "placa".
 * El código del ticket no se recibe: lo asigna la base de datos.
 */
@Service
@Transactional(readOnly = true)
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final TipoVehiculoRepository tipoVehiculoRepository;
    private final TicketMapper mapper;

    // Inyección por constructor: dependencias explícitas, inmutables y fáciles de probar
    public TicketServiceImpl(TicketRepository ticketRepository,
                             TipoVehiculoRepository tipoVehiculoRepository,
                             TicketMapper mapper) {
        this.ticketRepository = ticketRepository;
        this.tipoVehiculoRepository = tipoVehiculoRepository;
        this.mapper = mapper;
    }

    @Override
    public List<TicketResponse> listar() {
        return ticketRepository.findAllByOrderByIdAsc().stream().map(mapper::toResponse).toList();
    }

    @Override
    public TicketResponse buscarPorId(Long id) {
        return mapper.toResponse(obtener(id));
    }

    @Override
    public TicketResponse buscarPorCodigo(String codigo) {
        String c = normalizarCodigo(codigo);
        return ticketRepository.findByCodigo(c)
                .map(mapper::toResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un ticket con código " + c));
    }

    @Override
    @Transactional
    public TicketResponse crear(TicketRequest req) {
        TipoVehiculo tipo = obtenerTipo(req.tipoVehiculoId());
        validarPlacaSegunTipo(req.placa(), tipo);
        if (req.estado() == EstadoTicket.ABIERTO && req.placa() != null
                && ticketRepository.existsByPlacaAndEstado(req.placa(), EstadoTicket.ABIERTO)) {
            throw placaConTicketAbierto(req.placa());
        }
        Ticket ticket = new Ticket();
        mapper.copiar(req, tipo, ticket);
        // saveAndFlush: si la BD rechaza (UNIQUE/CHECK) el error sale aquí y se traduce a 409
        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    @Override
    @Transactional
    public TicketResponse actualizar(Long id, TicketRequest req) {
        Ticket ticket = obtener(id);
        TipoVehiculo tipo = obtenerTipo(req.tipoVehiculoId());
        validarPlacaSegunTipo(req.placa(), tipo);
        if (req.estado() == EstadoTicket.ABIERTO && req.placa() != null
                && ticketRepository.existsByPlacaAndEstadoAndIdNot(req.placa(), EstadoTicket.ABIERTO, id)) {
            throw placaConTicketAbierto(req.placa());
        }
        mapper.copiar(req, tipo, ticket);
        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        ticketRepository.delete(obtener(id));
    }

    // ----------------- auxiliares -----------------

    private Ticket obtener(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el ticket con id " + id));
    }

    private TipoVehiculo obtenerTipo(Long id) {
        return tipoVehiculoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el tipo de vehículo con id " + id));
    }

    /** La placa es obligatoria o prohibida según el tipo de vehículo. */
    private void validarPlacaSegunTipo(String placa, TipoVehiculo tipo) {
        if (tipo.isRequierePlaca() && placa == null) {
            throw new ValidacionException("placa", "La placa es obligatoria para " + tipo.getNombre() + ".");
        }
        if (!tipo.isRequierePlaca() && placa != null) {
            throw new ValidacionException("placa",
                    tipo.getNombre() + " no lleva placa: deje el campo vacío. Se identifica con el código del ticket.");
        }
    }

    /** Acepta "TK-000123", "tk-123" o "123" y lo deja como TK-000123. */
    static String normalizarCodigo(String codigo) {
        String c = codigo == null ? "" : codigo.trim().toUpperCase();
        String digitos = c.startsWith("TK-") ? c.substring(3) : c;
        if (!digitos.matches("\\d{1,9}")) {
            return c;
        }
        String sinCeros = digitos.replaceFirst("^0+(?=\\d)", "");
        return "TK-" + "0".repeat(Math.max(0, 6 - sinCeros.length())) + sinCeros;
    }

    private ReglaNegocioException placaConTicketAbierto(String placa) {
        return new ReglaNegocioException(
                "La placa " + placa + " ya tiene un ticket ABIERTO. Cierre ese ticket antes de registrar otro.");
    }
}
