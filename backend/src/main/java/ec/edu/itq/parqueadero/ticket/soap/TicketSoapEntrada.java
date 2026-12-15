package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;

/** Ticket que envía un sistema externo en la carga masiva. fechaIngreso en ISO: 2026-12-15T09:30:00 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ticketEntrada", propOrder = {"codigo", "placa", "fechaIngreso", "horas", "estado", "tipoVehiculoId"})
public class TicketSoapEntrada {

    private String codigo;
    private String placa;
    private String fechaIngreso;
    private BigDecimal horas;
    private String estado;
    private Long tipoVehiculoId;

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }
    public String getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(String fechaIngreso) { this.fechaIngreso = fechaIngreso; }
    public BigDecimal getHoras() { return horas; }
    public void setHoras(BigDecimal horas) { this.horas = horas; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Long getTipoVehiculoId() { return tipoVehiculoId; }
    public void setTipoVehiculoId(Long tipoVehiculoId) { this.tipoVehiculoId = tipoVehiculoId; }
}
