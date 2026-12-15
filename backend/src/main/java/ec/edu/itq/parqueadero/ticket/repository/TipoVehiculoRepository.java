package ec.edu.itq.parqueadero.ticket.repository;

import ec.edu.itq.parqueadero.ticket.model.TipoVehiculo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoVehiculoRepository extends JpaRepository<TipoVehiculo, Long> {

    List<TipoVehiculo> findAllByOrderByNombreAsc();
}
