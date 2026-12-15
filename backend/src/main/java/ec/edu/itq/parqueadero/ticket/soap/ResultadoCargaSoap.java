package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.util.ArrayList;
import java.util.List;

/** Resumen de la carga masiva: cuántos llegaron, cuántos se registraron y el detalle de cada uno. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "resultadoCarga", propOrder = {"usuario", "recibidos", "registrados", "rechazados", "milisegundos", "detalle"})
public class ResultadoCargaSoap {

    private String usuario;
    private int recibidos;
    private int registrados;
    private int rechazados;
    private long milisegundos;
    @XmlElement(name = "item")
    private List<ResultadoItemSoap> detalle = new ArrayList<>();

    public ResultadoCargaSoap() {
        // requerido por JAXB
    }

    public ResultadoCargaSoap(String usuario, List<ResultadoItemSoap> detalle, long milisegundos) {
        this.usuario = usuario;
        this.detalle = detalle;
        this.recibidos = detalle.size();
        this.registrados = (int) detalle.stream().filter(ResultadoItemSoap::isRegistrado).count();
        this.rechazados = recibidos - registrados;
        this.milisegundos = milisegundos;
    }

    public String getUsuario() { return usuario; }
    public int getRecibidos() { return recibidos; }
    public int getRegistrados() { return registrados; }
    public int getRechazados() { return rechazados; }
    public long getMilisegundos() { return milisegundos; }
    public List<ResultadoItemSoap> getDetalle() { return detalle; }
}
