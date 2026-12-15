package ec.edu.itq.parqueadero.ticket.repository;

import ec.edu.itq.parqueadero.ticket.model.EstadoTicket;
import ec.edu.itq.parqueadero.ticket.model.Ticket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Capa de datos. Spring Data genera las consultas (con PreparedStatement) a partir del nombre del método.
 * @EntityGraph trae el tipo_vehiculo en el mismo SELECT (JOIN) y evita el problema N+1.
 */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @EntityGraph(attributePaths = "tipoVehiculo")
    List<Ticket> findAllByOrderByIdAsc();

    @Override
    @EntityGraph(attributePaths = "tipoVehiculo")
    Optional<Ticket> findById(Long id);

    @EntityGraph(attributePaths = "tipoVehiculo")
    Optional<Ticket> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    /** Regla de negocio: ¿la placa ya tiene un ticket en ese estado? */
    boolean existsByPlacaAndEstado(String placa, EstadoTicket estado);

    /** Igual que el anterior, pero ignorando el ticket que se está editando. */
    boolean existsByPlacaAndEstadoAndIdNot(String placa, EstadoTicket estado, Long id);
}
