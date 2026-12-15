package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.common.exception.RecursoNoEncontradoException;
import ec.edu.itq.parqueadero.common.exception.ReglaNegocioException;
import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.mapper.TicketMapper;
import ec.edu.itq.parqueadero.ticket.model.EstadoTicket;
import ec.edu.itq.parqueadero.ticket.model.Ticket;
import ec.edu.itq.parqueadero.ticket.repository.TicketRepository;
import ec.edu.itq.parqueadero.ticket.repository.TipoVehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Prueba unitaria de la regla de negocio, sin base de datos (repositorios simulados con Mockito). */
class TicketServiceImplTest {

    private TicketRepository ticketRepository;
    private TicketServiceImpl service;

    @BeforeEach
    void setUp() {
        ticketRepository = mock(TicketRepository.class);
        TipoVehiculoRepository tipoRepository = mock(TipoVehiculoRepository.class);
        service = new TicketServiceImpl(ticketRepository, tipoRepository, new TicketMapper());
    }

    private TicketRequest request(EstadoTicket estado) {
        return new TicketRequest("TK-0100", "PBA-1234", LocalDateTime.now().minusHours(1),
                BigDecimal.ONE, estado, 1L);
    }

    @Test
    void crear_placaConTicketAbierto_lanza409() {
        when(ticketRepository.existsByPlacaAndEstado("PBA-1234", EstadoTicket.ABIERTO)).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request(EstadoTicket.ABIERTO)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ya tiene un ticket ABIERTO");
        verify(ticketRepository, never()).saveAndFlush(any());
    }

    @Test
    void crear_codigoDuplicado_lanza409() {
        when(ticketRepository.existsByCodigo("TK-0100")).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request(EstadoTicket.CERRADO)))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void actualizar_reabrirConOtroTicketAbierto_lanza409() {
        when(ticketRepository.findById(7L)).thenReturn(Optional.of(new Ticket()));
        when(ticketRepository.existsByPlacaAndEstadoAndIdNot("PBA-1234", EstadoTicket.ABIERTO, 7L)).thenReturn(true);

        assertThatThrownBy(() -> service.actualizar(7L, request(EstadoTicket.ABIERTO)))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void buscarPorCodigo_inexistente_lanza404() {
        when(ticketRepository.findByCodigo("TK-9999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorCodigo("TK-9999"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
