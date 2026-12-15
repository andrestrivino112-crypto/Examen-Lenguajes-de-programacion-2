package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.common.exception.RecursoNoEncontradoException;
import ec.edu.itq.parqueadero.common.exception.ReglaNegocioException;
import ec.edu.itq.parqueadero.common.exception.ValidacionException;
import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.mapper.TicketMapper;
import ec.edu.itq.parqueadero.ticket.model.EstadoTicket;
import ec.edu.itq.parqueadero.ticket.model.Ticket;
import ec.edu.itq.parqueadero.ticket.model.TipoVehiculo;
import ec.edu.itq.parqueadero.ticket.repository.TicketRepository;
import ec.edu.itq.parqueadero.ticket.repository.TipoVehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Prueba unitaria de las reglas de negocio, sin base de datos (repositorios simulados con Mockito). */
class TicketServiceImplTest {

    private static final TipoVehiculo AUTOMOVIL = new TipoVehiculo("Automóvil", new BigDecimal("1.50"), true);
    private static final TipoVehiculo BICICLETA = new TipoVehiculo("Bicicleta", new BigDecimal("0.25"), false);

    private TicketRepository ticketRepository;
    private TicketServiceImpl service;

    @BeforeEach
    void setUp() {
        ticketRepository = mock(TicketRepository.class);
        TipoVehiculoRepository tipoRepository = mock(TipoVehiculoRepository.class);
        when(tipoRepository.findById(1L)).thenReturn(Optional.of(AUTOMOVIL));
        when(tipoRepository.findById(5L)).thenReturn(Optional.of(BICICLETA));
        service = new TicketServiceImpl(ticketRepository, tipoRepository, new TicketMapper());
    }

    private TicketRequest request(String placa, EstadoTicket estado, long tipoId) {
        return new TicketRequest(placa, LocalDateTime.now().minusHours(1), BigDecimal.ONE, estado, tipoId);
    }

    @Test
    void crear_placaConTicketAbierto_lanza409() {
        when(ticketRepository.existsByPlacaAndEstado("PBA-1234", EstadoTicket.ABIERTO)).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request("PBA-1234", EstadoTicket.ABIERTO, 1L)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ya tiene un ticket ABIERTO");
        verify(ticketRepository, never()).saveAndFlush(any());
    }

    @Test
    void crear_automovilSinPlaca_lanza400EnPlaca() {
        assertThatThrownBy(() -> service.crear(request(null, EstadoTicket.CERRADO, 1L)))
                .isInstanceOf(ValidacionException.class)
                .hasMessageContaining("obligatoria")
                .extracting("campo").isEqualTo("placa");
        verify(ticketRepository, never()).saveAndFlush(any());
    }

    @Test
    void crear_bicicletaConPlaca_lanza400EnPlaca() {
        assertThatThrownBy(() -> service.crear(request("ABC-1234", EstadoTicket.ABIERTO, 5L)))
                .isInstanceOf(ValidacionException.class)
                .hasMessageContaining("no lleva placa");
    }

    @Test
    void crear_bicicletaSinPlaca_noConsultaLaReglaDePlaca() {
        Ticket guardado = new Ticket();
        guardado.setTipoVehiculo(BICICLETA);
        guardado.setHoras(BigDecimal.ONE);
        when(ticketRepository.saveAndFlush(any())).thenReturn(guardado);

        assertThat(service.crear(request(null, EstadoTicket.ABIERTO, 5L)).placa()).isNull();
        verify(ticketRepository, never()).existsByPlacaAndEstado(anyString(), any());
    }

    @Test
    void actualizar_reabrirConOtroTicketAbierto_lanza409() {
        when(ticketRepository.findById(7L)).thenReturn(Optional.of(new Ticket()));
        when(ticketRepository.existsByPlacaAndEstadoAndIdNot("PBA-1234", EstadoTicket.ABIERTO, 7L)).thenReturn(true);

        assertThatThrownBy(() -> service.actualizar(7L, request("PBA-1234", EstadoTicket.ABIERTO, 1L)))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void buscarPorCodigo_inexistente_lanza404() {
        when(ticketRepository.findByCodigo("TK-009999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorCodigo("TK-009999"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void normalizarCodigo_aceptaNumeroOMinusculas() {
        assertThat(TicketServiceImpl.normalizarCodigo("123")).isEqualTo("TK-000123");
        assertThat(TicketServiceImpl.normalizarCodigo(" tk-45 ")).isEqualTo("TK-000045");
        assertThat(TicketServiceImpl.normalizarCodigo("TK-000007")).isEqualTo("TK-000007");
        assertThat(TicketServiceImpl.normalizarCodigo("TK-1234567")).isEqualTo("TK-1234567");
    }
}
