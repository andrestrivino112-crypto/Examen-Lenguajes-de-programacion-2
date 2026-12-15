package ec.edu.itq.parqueadero.ticket.controller;

import ec.edu.itq.parqueadero.ticket.dto.TipoVehiculoResponse;
import ec.edu.itq.parqueadero.ticket.service.TipoVehiculoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Alimenta el select del formulario (RF6). */
@RestController
@RequestMapping("/api/v1/tipos-vehiculo")
public class TipoVehiculoController {

    private final TipoVehiculoService tipoVehiculoService;

    public TipoVehiculoController(TipoVehiculoService tipoVehiculoService) {
        this.tipoVehiculoService = tipoVehiculoService;
    }

    @GetMapping
    public List<TipoVehiculoResponse> listar() {
        return tipoVehiculoService.listar();
    }
}
