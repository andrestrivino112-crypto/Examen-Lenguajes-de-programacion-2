package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;

/** Respuesta SOAP (JAXB). Se usa una clase propia porque JAXB necesita constructor vacío. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ticket", propOrder = {"id", "codigo", "placa", "fechaIngreso", "horas", "estado",
        "tipoVehiculo", "tarifaHora", "valorPagar"})
public class TicketSoap {

    private Long id;
    private String codigo;
    private String placa;
    private String fechaIngreso;
    private BigDecimal horas;
    private String estado;
    private String tipoVehiculo;
    private BigDecimal tarifaHora;
    private BigDecimal valorPagar;

    public TicketSoap() {
        // requerido por JAXB
    }

    public TicketSoap(Long id, String codigo, String placa, String fechaIngreso, BigDecimal horas, String estado,
                      String tipoVehiculo, BigDecimal tarifaHora, BigDecimal valorPagar) {
        this.id = id;
        this.codigo = codigo;
        this.placa = placa;
        this.fechaIngreso = fechaIngreso;
        this.horas = horas;
        this.estado = estado;
        this.tipoVehiculo = tipoVehiculo;
        this.tarifaHora = tarifaHora;
        this.valorPagar = valorPagar;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getPlaca() { return placa; }
    public String getFechaIngreso() { return fechaIngreso; }
    public BigDecimal getHoras() { return horas; }
    public String getEstado() { return estado; }
    public String getTipoVehiculo() { return tipoVehiculo; }
    public BigDecimal getTarifaHora() { return tarifaHora; }
    public BigDecimal getValorPagar() { return valorPagar; }
}
