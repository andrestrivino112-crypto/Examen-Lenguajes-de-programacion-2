package ec.edu.itq.externo;

import ec.edu.itq.externo.envio.EnviadorSoap;
import ec.edu.itq.externo.fuente.FuenteTickets;
import ec.edu.itq.externo.fuente.GeneradorAleatorio;
import ec.edu.itq.externo.fuente.LectorCsv;
import ec.edu.itq.externo.soap.CargaMasivaFault;
import ec.edu.itq.externo.soap.ResultadoCarga;
import ec.edu.itq.externo.soap.ResultadoItem;
import ec.edu.itq.externo.soap.Ticket;
import ec.edu.itq.externo.soap.TicketEntrada;
import ec.edu.itq.externo.soap.TicketNoEncontradoFault;
import jakarta.xml.ws.WebServiceException;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SISTEMA EXTERNO · envía tickets en lote al parqueadero por SOAP (operación registrarTicketsMasivo).
 *
 * Ejemplos:
 *   java -jar target/cliente-soap-tickets.jar --generar 500
 *   java -jar target/cliente-soap-tickets.jar --generar 300 --errores 10 --lote 50
 *   java -jar target/cliente-soap-tickets.jar --csv datos/ejemplo-tickets.csv
 *   java -jar target/cliente-soap-tickets.jar --consultar TK-000010
 */
public final class ClienteCargaMasiva {

    private static final boolean COLOR = System.getenv("NO_COLOR") == null && System.console() != null;
    private static final String VERDE = color("\u001B[32m");
    private static final String ROJO = color("\u001B[31m");
    private static final String NARANJA = color("\u001B[33m");
    private static final String MORADO = color("\u001B[35m");
    private static final String FIN = color("\u001B[0m");

    private ClienteCargaMasiva() {
    }

    public static void main(String[] args) {
        Map<String, String> op = leerArgumentos(args);
        if (op.containsKey("ayuda") || (!op.containsKey("generar") && !op.containsKey("csv") && !op.containsKey("consultar"))) {
            ayuda();
            return;
        }
        String url = op.getOrDefault("url", "http://localhost:8081/ws/tickets");
        String token = op.get("token");
        String usuario = token == null ? op.getOrDefault("usuario", "operador") : null;
        String clave = op.getOrDefault("clave", "operador123");

        banner(url, token != null ? "token JWT" : usuario);
        EnviadorSoap enviador = new EnviadorSoap(url, usuario, clave, token);

        try {
            if (op.containsKey("generar") || op.containsKey("csv")) {
                int codigoSalida = cargar(enviador, crearFuente(op), entero(op, "lote", 100), op.get("reporte"),
                        op.containsKey("detalle"));
                if (codigoSalida != 0) System.exit(codigoSalida);
            }
            if (op.containsKey("consultar")) {
                consultar(enviador, op.get("consultar"));
            }
        } catch (WebServiceException e) {
            System.err.println(ROJO + "✕ No se pudo hablar con el servidor SOAP en " + url + FIN);
            System.err.println("  ¿Está levantado el backend del parqueadero? Detalle: " + causaRaiz(e));
            System.exit(2);
        } catch (Exception e) {
            System.err.println(ROJO + "✕ " + e.getMessage() + FIN);
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------ carga masiva

    private static int cargar(EnviadorSoap enviador, FuenteTickets fuente, int tamLote, String reporte, boolean detalle)
            throws Exception {
        if (tamLote < 1 || tamLote > 1000) {
            throw new IllegalArgumentException("--lote debe estar entre 1 y 1000 (el servidor acepta máximo 1000 por petición).");
        }
        List<TicketEntrada> tickets = fuente.leer();
        int totalLotes = (tickets.size() + tamLote - 1) / tamLote;
        System.out.printf("Fuente: %s%nTickets a enviar: %d en %d lote(s) de hasta %d%n%n",
                fuente.descripcion(), tickets.size(), totalLotes, tamLote);

        List<ResultadoItem> todos = new ArrayList<>();
        int registrados = 0;
        long inicio = System.currentTimeMillis();

        for (int n = 0; n < totalLotes; n++) {
            int desde = n * tamLote;
            List<TicketEntrada> lote = tickets.subList(desde, Math.min(desde + tamLote, tickets.size()));
            ResultadoCarga r;
            try {
                r = enviador.enviarLote(lote);
            } catch (CargaMasivaFault f) {
                // SOAP Fault: el servidor rechazó el lote completo (credenciales o tamaño)
                System.out.println(ROJO + "✕ SOAP Fault [" + f.getFaultInfo().getTipo() + "] " + f.getFaultInfo().getMensaje() + FIN);
                return 3;
            }
            // el índice del servidor es relativo al lote: se pasa a índice global
            for (ResultadoItem item : r.getItem()) {
                item.setIndice(item.getIndice() + desde);
            }
            todos.addAll(r.getItem());
            registrados += r.getRegistrados();
            System.out.printf("Lote %3d/%-3d %s  %s%4d registrados%s  %s%4d rechazados%s  (%d ms en el servidor)%n",
                    n + 1, totalLotes, barra(n + 1, totalLotes), VERDE, r.getRegistrados(), FIN,
                    r.getRechazados() > 0 ? ROJO : "", r.getRechazados(), FIN, r.getMilisegundos());
        }

        long total = System.currentTimeMillis() - inicio;
        int rechazados = todos.size() - registrados;
        System.out.printf("%n%s══ RESUMEN ══%s  enviados %d · %sregistrados %d%s · %srechazados %d%s · %.1f s%n",
                NARANJA, FIN, todos.size(), VERDE, registrados, FIN, ROJO, rechazados, FIN, total / 1000.0);
        List<String> codigos = todos.stream().filter(ResultadoItem::isRegistrado).map(ResultadoItem::getCodigo).toList();
        if (!codigos.isEmpty()) {
            System.out.printf("Códigos asignados por el servidor: %s%s%s … %s%s%s (búsquelos en el tablero)%n",
                    VERDE, codigos.get(0), FIN, VERDE, codigos.get(codigos.size() - 1), FIN);
        }

        List<ResultadoItem> errores = todos.stream().filter(i -> !i.isRegistrado()).toList();
        if (!errores.isEmpty()) {
            int mostrar = detalle ? errores.size() : Math.min(15, errores.size());
            System.out.println("\nRechazados" + (mostrar < errores.size() ? " (primeros " + mostrar + "; use --detalle para ver todos)" : "") + ":");
            for (ResultadoItem e : errores.subList(0, mostrar)) {
                System.out.printf("  #%-5d %-9s %s%n", e.getIndice(), nulo(e.getPlaca()), e.getError());
            }
        }
        if (reporte != null) {
            escribirReporte(Path.of(reporte), todos);
            System.out.println("\nReporte completo: " + Path.of(reporte).toAbsolutePath());
        }
        return 0;
    }

    // ------------------------------------------------------------------ consulta

    private static void consultar(EnviadorSoap enviador, String codigo) {
        System.out.println("\nconsultarTicketPorCodigo(" + codigo + ")");
        try {
            Ticket t = enviador.consultar(codigo);
            System.out.printf("  %s%s%s  placa %s · %s · %s · %s h · $%s%n", VERDE, t.getCodigo(), FIN,
                    t.getPlaca() == null ? "(sin placa)" : t.getPlaca(),
                    t.getTipoVehiculo(), t.getEstado(), t.getHoras(), t.getValorPagar());
        } catch (TicketNoEncontradoFault f) {
            System.out.println("  " + ROJO + "SOAP Fault: " + f.getFaultInfo().getMensaje() + FIN);
        }
    }

    // ------------------------------------------------------------------ auxiliares

    private static FuenteTickets crearFuente(Map<String, String> op) {
        if (op.containsKey("csv")) {
            return new LectorCsv(Path.of(op.get("csv")));
        }
        List<Long> tipos = ids(op.getOrDefault("tipos", "1,2,3,4,5"), "tipos");
        Set<Long> sinPlaca = new HashSet<>(ids(op.getOrDefault("sin-placa", "5"), "sin-placa"));
        return new GeneradorAleatorio(entero(op, "generar", 100), entero(op, "errores", 0), tipos, sinPlaca,
                Long.parseLong(op.getOrDefault("semilla", String.valueOf(System.nanoTime()))));
    }

    private static List<Long> ids(String texto, String opcion) {
        try {
            return Arrays.stream(texto.split(",")).map(String::strip).map(Long::valueOf).toList();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + opcion + " debe ser una lista de ids, por ejemplo 1,2,3.");
        }
    }

    private static void escribirReporte(Path archivo, List<ResultadoItem> items) throws Exception {
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(archivo, StandardCharsets.UTF_8))) {
            w.println("indice,codigo,placa,registrado,id,error");
            for (ResultadoItem i : items) {
                w.printf("%d,%s,%s,%s,%s,\"%s\"%n", i.getIndice(), nulo(i.getCodigo()), nulo(i.getPlaca()),
                        i.isRegistrado(), i.getId() == null ? "" : i.getId(),
                        i.getError() == null ? "" : i.getError().replace("\"", "'"));
            }
        }
    }

    /** Acepta --clave valor y --clave=valor. Las banderas sin valor quedan como "true". */
    private static Map<String, String> leerArgumentos(String[] args) {
        Map<String, String> op = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            if (!args[i].startsWith("--")) continue;
            String a = args[i].substring(2);
            int igual = a.indexOf('=');
            if (igual >= 0) {
                op.put(a.substring(0, igual), a.substring(igual + 1));
            } else if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                op.put(a, args[++i]);
            } else {
                op.put(a, "true");
            }
        }
        return op;
    }

    private static int entero(Map<String, String> op, String clave, int defecto) {
        try {
            return op.containsKey(clave) ? Integer.parseInt(op.get(clave)) : defecto;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + clave + " debe ser un número entero.");
        }
    }

    private static String barra(int hecho, int total) {
        int llenos = (int) Math.round(20.0 * hecho / total);
        return MORADO + "[" + "█".repeat(llenos) + "·".repeat(20 - llenos) + "]" + FIN;
    }

    private static String causaRaiz(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.getClass().getSimpleName() + ": " + t.getMessage();
    }

    private static String nulo(String s) {
        return s == null ? "-" : s;
    }

    private static String color(String codigo) {
        return COLOR ? codigo : "";
    }

    private static void banner(String url, String credencial) {
        System.out.println(NARANJA + "┏━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┓");
        System.out.println("┃  SISTEMA EXTERNO · CARGA MASIVA DE TICKETS     ┃");
        System.out.println("┗━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━┛" + FIN);
        System.out.println("Servidor SOAP: " + url + "   credencial: " + credencial + "\n");
    }

    private static void ayuda() {
        System.out.println("""
                Sistema externo · carga masiva de tickets al parqueadero por SOAP

                Uso: java -jar target/cliente-soap-tickets.jar [opciones]

                Qué enviar (una de las dos):
                  --generar N          genera N tickets aleatorios (el servidor les asigna el código)
                    --errores P        porcentaje de tickets inválidos a propósito (0-100, por defecto 0)
                    --tipos 1,2,3      ids de tipo_vehiculo a usar (por defecto 1,2,3,4,5)
                    --sin-placa 5      ids de los tipos que no llevan placa (por defecto 5 = Bicicleta)
                    --semilla S        misma semilla = mismos datos
                  --csv archivo.csv    lee los tickets de un CSV (ver datos/ejemplo-tickets.csv)

                Envío:
                  --lote N             tickets por petición SOAP (por defecto 100, máximo 1000)
                  --url URL            por defecto http://localhost:8081/ws/tickets
                  --usuario U --clave C  autenticación Basic (por defecto operador / operador123)
                  --token JWT          autenticación Bearer en lugar de usuario y clave
                  --reporte archivo.csv  guarda el resultado de cada ticket
                  --detalle            muestra todos los rechazados (no solo 15)

                Consulta:
                  --consultar TK-000001  llama a consultarTicketPorCodigo (también acepta solo el número)
                """);
    }
}
