package ec.edu.itq.parqueadero.ticket.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Tabla relacionada: tipo_vehiculo (catálogo con la tarifa por hora). */
@Entity
@Table(name = "tipo_vehiculo")
public class TipoVehiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String nombre;

    @Column(name = "tarifa_hora", nullable = false, precision = 10, scale = 2)
    private BigDecimal tarifaHora;

    protected TipoVehiculo() {
        // requerido por JPA
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public BigDecimal getTarifaHora() { return tarifaHora; }
}
