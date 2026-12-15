package ec.edu.itq.parqueadero.ticket.service;

import ec.edu.itq.parqueadero.common.exception.RecursoNoEncontradoException;
import ec.edu.itq.parqueadero.common.exception.ReglaNegocioException;
import ec.edu.itq.parqueadero.common.exception.ValidacionException;
import ec.edu.itq.parqueadero.ticket.dto.ResultadoCarga;
import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.stream.Collectors;

/**
 * Reutiliza TicketService.crear(): los tickets cargados por SOAP pasan por las mismas validaciones
 * (Bean Validation), las mismas reglas de negocio (placa con un solo ticket ABIERTO, placa según el
 * tipo de vehículo) y las mismas restricciones de la BD que los creados desde REST o desde el front.
 * El código de cada ticket lo genera la BD y vuelve en el resultado.
 *
 * No es @Transactional a propósito: cada ticket se guarda en su propia transacción (la de
 * TicketService.crear), así un ticket rechazado no deshace los demás del lote.
 */
@Service
public class CargaMasivaServiceImpl implements CargaMasivaService {

    private final TicketService ticketService;
    private final Validator validator;

    public CargaMasivaServiceImpl(TicketService ticketService, Validator validator) {
        this.ticketService = ticketService;
        this.validator = validator;
    }

    @Override
    public ResultadoCarga registrar(int indice, TicketRequest req) {
        // 1) Bean Validation: lo mismo que hace @Valid en el Controller REST
        var violaciones = validator.validate(req);
        if (!violaciones.isEmpty()) {
            String detalle = violaciones.stream()
                    .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                    .map(this::describir)
                    .collect(Collectors.joining("; "));
            return ResultadoCarga.rechazado(indice, req.placa(), "400 " + detalle);
        }
        // 2) Regla de negocio y BD: las mismas excepciones que REST traduce a 404/409
        try {
            return ResultadoCarga.ok(indice, ticketService.crear(req));
        } catch (ValidacionException e) {
            return ResultadoCarga.rechazado(indice, req.placa(), "400 " + e.getCampo() + ": " + e.getMessage());
        } catch (ReglaNegocioException e) {
            return ResultadoCarga.rechazado(indice, req.placa(), "409 " + e.getMessage());
        } catch (RecursoNoEncontradoException e) {
            return ResultadoCarga.rechazado(indice, req.placa(), "404 " + e.getMessage());
        } catch (DataIntegrityViolationException e) {
            return ResultadoCarga.rechazado(indice, req.placa(),
                    "409 La base de datos rechazó el ticket (placa con ticket ABIERTO o placa que no corresponde al tipo).");
        }
    }

    private String describir(ConstraintViolation<TicketRequest> v) {
        return v.getPropertyPath() + ": " + v.getMessage();
    }
}
