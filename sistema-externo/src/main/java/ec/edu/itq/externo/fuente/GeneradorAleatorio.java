package ec.edu.itq.externo.fuente;

import ec.edu.itq.externo.soap.TicketEntrada;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Simula el sistema de garitas de otro parqueadero: genera tickets con placas ecuatorianas,
 * fechas de las últimas 72 horas y ~30 % de tickets ABIERTO.
 * Con porcentajeErrores > 0 mete a propósito tickets inválidos para probar los rechazos.
 */
public class GeneradorAleatorio implements FuenteTickets {

    private static final String PROVINCIAS = "PGAIHTLMCENOUXRSKVWYZBJQ";
    private static final String LETRAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final int cantidad;
    private final int desdeCodigo;
    private final int porcentajeErrores;
    private final List<Long> tipos;
    private final Random random;

    public GeneradorAleatorio(int cantidad, int desdeCodigo, int porcentajeErrores, List<Long> tipos, long semilla) {
        if (desdeCodigo + cantidad - 1 > 9999) {
            throw new IllegalArgumentException("Los códigos llegan hasta TK-9999: reduzca --generar o --desde-codigo.");
        }
        this.cantidad = cantidad;
        this.desdeCodigo = desdeCodigo;
        this.porcentajeErrores = porcentajeErrores;
        this.tipos = tipos;
        this.random = new Random(semilla);
    }

    @Override
    public String descripcion() {
        return cantidad + " tickets aleatorios (TK-" + desdeCodigo + " a TK-" + (desdeCodigo + cantidad - 1)
                + (porcentajeErrores > 0 ? ", " + porcentajeErrores + " % inválidos a propósito" : "") + ")";
    }

    @Override
    public List<TicketEntrada> leer() {
        List<TicketEntrada> lista = new ArrayList<>(cantidad);
        Set<String> placasUsadas = new HashSet<>();
        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);

        for (int i = 0; i < cantidad; i++) {
            String placa;
            do {
                placa = "" + letra(PROVINCIAS) + letra(LETRAS) + letra(LETRAS) + "-" + String.format("%04d", random.nextInt(10000));
            } while (!placasUsadas.add(placa));

            boolean abierto = random.nextInt(100) < 30;
            BigDecimal horas = abierto
                    ? decimal(random.nextDouble() * 6)
                    : decimal(0.25 + random.nextDouble() * 23.75);
            TicketEntrada t = Tickets.nuevo(
                    String.format("TK-%04d", desdeCodigo + i),
                    placa,
                    ahora.minusMinutes(random.nextInt(72 * 60)).toString(),
                    horas,
                    abierto ? "ABIERTO" : "CERRADO",
                    tipos.get(random.nextInt(tipos.size())));

            if (random.nextInt(100) < porcentajeErrores) {
                estropear(t);
            }
            lista.add(t);
        }
        return lista;
    }

    /** Daña un ticket de 5 maneras distintas: cada una prueba una barrera del servidor. */
    private void estropear(TicketEntrada t) {
        switch (random.nextInt(5)) {
            case 0 -> t.setPlaca(t.getPlaca().toLowerCase());          // 400 formato de placa
            case 1 -> t.setHoras(new BigDecimal("30.00"));             // 400 horas fuera de rango
            case 2 -> t.setEstado("PERDIDO");                          // 400 estado inexistente
            case 3 -> t.setTipoVehiculoId(999L);                       // 404 tipo de vehículo
            default -> {                                               // 409 regla de negocio
                t.setPlaca("PBA-1234");                                // ya tiene un ticket ABIERTO en la semilla
                t.setEstado("ABIERTO");
            }
        }
    }

    private char letra(String alfabeto) {
        return alfabeto.charAt(random.nextInt(alfabeto.length()));
    }

    private BigDecimal decimal(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP);
    }
}
