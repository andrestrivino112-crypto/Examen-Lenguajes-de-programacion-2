package ec.edu.itq.parqueadero.ticket.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Resultado de un ticket del lote (índice empieza en 0, en el mismo orden en que se envió). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "resultadoItem", propOrder = {"indice", "codigo", "placa", "registrado", "id", "error"})
public class ResultadoItemSoap {

    private int indice;
    private String codigo;
    private String placa;
    private boolean registrado;
    private Long id;
    private String error;

    public ResultadoItemSoap() {
        // requerido por JAXB
    }

    public ResultadoItemSoap(int indice, String codigo, String placa, boolean registrado, Long id, String error) {
        this.indice = indice;
        this.codigo = codigo;
        this.placa = placa;
        this.registrado = registrado;
        this.id = id;
        this.error = error;
    }

    public int getIndice() { return indice; }
    public String getCodigo() { return codigo; }
    public String getPlaca() { return placa; }
    public boolean isRegistrado() { return registrado; }
    public Long getId() { return id; }
    public String getError() { return error; }
}
