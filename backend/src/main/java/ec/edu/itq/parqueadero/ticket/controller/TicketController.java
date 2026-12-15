package ec.edu.itq.parqueadero.ticket.controller;

import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.dto.TicketResponse;
import ec.edu.itq.parqueadero.ticket.service.TicketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Controller delgado: recibe HTTP, valida el DTO con @Valid y delega en el Service.
 * No contiene reglas de negocio ni accede al Repository.
 */
@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    /** 200 OK */
    @GetMapping
    public List<TicketResponse> listar() {
        return ticketService.listar();
    }

    /** 200 OK | 400 | 404 */
    @GetMapping("/{id}")
    public TicketResponse buscarPorId(@PathVariable @Positive(message = "El id debe ser positivo") Long id) {
        return ticketService.buscarPorId(id);
    }

    /** Búsqueda por el código automático: TK-000123, tk-123 o 123. 200 OK | 400 | 404 */
    @GetMapping("/codigo/{codigo}")
    public TicketResponse buscarPorCodigo(
            @PathVariable @Pattern(regexp = "^(?i)(TK-)?\\d{1,9}$",
                    message = "El código debe tener la forma TK-000123 (o solo el número)") String codigo) {
        return ticketService.buscarPorCodigo(codigo);
    }

    /** 201 Created + Location | 400 | 409 */
    @PostMapping
    public ResponseEntity<TicketResponse> crear(@Valid @RequestBody TicketRequest request) {
        TicketResponse creado = ticketService.crear(request);
        // Location relativa: no se arma con la cabecera Host de la petición, así nadie puede
        // hacer que apunte a otro dominio (inyección de cabecera Host / redirección abierta).
        return ResponseEntity.created(URI.create("/api/v1/tickets/" + creado.id())).body(creado);
    }

    /** 200 OK | 400 | 404 | 409 */
    @PutMapping("/{id}")
    public TicketResponse actualizar(@PathVariable @Positive(message = "El id debe ser positivo") Long id,
                                     @Valid @RequestBody TicketRequest request) {
        return ticketService.actualizar(id, request);
    }

    /** 204 No Content | 404 | 403 si el rol no es ADMIN (SecurityConfig) */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable @Positive(message = "El id debe ser positivo") Long id) {
        ticketService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
