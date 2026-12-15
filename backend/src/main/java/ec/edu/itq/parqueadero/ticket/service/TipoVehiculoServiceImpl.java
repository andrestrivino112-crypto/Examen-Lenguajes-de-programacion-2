package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.ticket.dto.TipoVehiculoResponse;
import ec.edu.itq.parqueadero.ticket.mapper.TicketMapper;
import ec.edu.itq.parqueadero.ticket.repository.TipoVehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TipoVehiculoServiceImpl implements TipoVehiculoService {

    private final TipoVehiculoRepository repository;
    private final TicketMapper mapper;

    public TipoVehiculoServiceImpl(TipoVehiculoRepository repository, TicketMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<TipoVehiculoResponse> listar() {
        return repository.findAllByOrderByNombreAsc().stream().map(mapper::toResponse).toList();
    }
}
