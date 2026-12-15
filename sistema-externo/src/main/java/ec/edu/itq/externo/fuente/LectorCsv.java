package ec.edu.itq.externo.fuente;

import ec.edu.itq.externo.soap.TicketEntrada;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee tickets de un CSV con cabecera:
 * codigo,placa,fechaIngreso,horas,estado,tipoVehiculoId
 * Los valores se envían tal cual: el servidor es quien valida (así se ve cada rechazo).
 */
public class LectorCsv implements FuenteTickets {

    private final Path archivo;

    public LectorCsv(Path archivo) {
        this.archivo = archivo;
    }

    @Override
    public String descripcion() {
        return "archivo CSV " + archivo;
    }

    @Override
    public List<TicketEntrada> leer() throws Exception {
        List<String> lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
        List<TicketEntrada> lista = new ArrayList<>();
        for (int n = 1; n < lineas.size(); n++) { // la línea 0 es la cabecera
            String linea = lineas.get(n).strip();
            if (linea.isEmpty() || linea.startsWith("#")) continue;
            String[] c = linea.split(",", -1);
            if (c.length < 6) {
                throw new IllegalArgumentException("Línea " + (n + 1) + ": se esperaban 6 columnas y hay " + c.length);
            }
            lista.add(Tickets.nuevo(c[0].strip(), c[1].strip(), c[2].strip(),
                    numero(c[3]), c[4].strip(), entero(c[5])));
        }
        return lista;
    }

    private BigDecimal numero(String s) {
        try {
            return s.isBlank() ? null : new BigDecimal(s.strip());
        } catch (NumberFormatException e) {
            return null; // el servidor responderá "Las horas son obligatorias"
        }
    }

    private Long entero(String s) {
        try {
            return s.isBlank() ? null : Long.valueOf(s.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
