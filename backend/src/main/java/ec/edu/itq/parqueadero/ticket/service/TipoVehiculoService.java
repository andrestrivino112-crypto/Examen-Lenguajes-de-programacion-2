package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.ticket.dto.TipoVehiculoResponse;

import java.util.List;

public interface TipoVehiculoService {

    List<TipoVehiculoResponse> listar();
}
