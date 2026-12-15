package ec.edu.itq.parqueadero.ticket.controller;

import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.dto.TicketResponse;
import ec.edu.itq.parqueadero.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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

    /** 200 OK | 404 */
    @GetMapping("/{id}")
    public TicketResponse buscarPorId(@PathVariable Long id) {
        return ticketService.buscarPorId(id);
    }

    /** 201 Created + Location | 400 | 409 */
    @PostMapping
    public ResponseEntity<TicketResponse> crear(@Valid @RequestBody TicketRequest request) {
        TicketResponse creado = ticketService.crear(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(location).body(creado);
    }

    /** 200 OK | 400 | 404 | 409 */
    @PutMapping("/{id}")
    public TicketResponse actualizar(@PathVariable Long id, @Valid @RequestBody TicketRequest request) {
        return ticketService.actualizar(id, request);
    }

    /** 204 No Content | 404 | 403 si el rol no es ADMIN (SecurityConfig) */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        ticketService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
