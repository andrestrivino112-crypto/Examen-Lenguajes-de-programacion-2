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
 * fechas de las últimas 72 horas y ~30 % de tickets ABIERTO. Los tipos sin placa (bicicleta)
 * se envían sin placa. El código no se envía: lo asigna el servidor.
 * Con porcentajeErrores > 0 mete a propósito tickets inválidos para probar los rechazos.
 */
public class GeneradorAleatorio implements FuenteTickets {

    private static final String PROVINCIAS = "PGAIHTLMCENOUXRSKVWYZBJQ";
    private static final String LETRAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final int cantidad;
    private final int porcentajeErrores;
    private final List<Long> tipos;
    private final Set<Long> tiposSinPlaca;
    private final Random random;

    public GeneradorAleatorio(int cantidad, int porcentajeErrores, List<Long> tipos, Set<Long> tiposSinPlaca,
                              long semilla) {
        if (cantidad < 1 || cantidad > 100_000) {
            throw new IllegalArgumentException("--generar debe estar entre 1 y 100000.");
        }
        if (porcentajeErrores < 0 || porcentajeErrores > 100) {
            throw new IllegalArgumentException("--errores debe estar entre 0 y 100.");
        }
        this.cantidad = cantidad;
        this.porcentajeErrores = porcentajeErrores;
        this.tipos = tipos;
        this.tiposSinPlaca = tiposSinPlaca;
        this.random = new Random(semilla);
    }

    @Override
    public String descripcion() {
        return cantidad + " tickets aleatorios"
                + (porcentajeErrores > 0 ? " (" + porcentajeErrores + " % inválidos a propósito)" : "");
    }

    @Override
    public List<TicketEntrada> leer() {
        List<TicketEntrada> lista = new ArrayList<>(cantidad);
        Set<String> placasUsadas = new HashSet<>();
        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);

        for (int i = 0; i < cantidad; i++) {
            Long tipo = tipos.get(random.nextInt(tipos.size()));
            String placa = null;
            if (!tiposSinPlaca.contains(tipo)) {
                do {
                    placa = "" + letra(PROVINCIAS) + letra(LETRAS) + letra(LETRAS) + "-" + String.format("%04d", random.nextInt(10000));
                } while (!placasUsadas.add(placa));
            }

            boolean abierto = random.nextInt(100) < 30;
            BigDecimal horas = abierto
                    ? decimal(random.nextDouble() * 6)
                    : decimal(0.25 + random.nextDouble() * 23.75);
            TicketEntrada t = Tickets.nuevo(
                    placa,
                    ahora.minusMinutes(random.nextInt(72 * 60)).toString(),
                    horas,
                    abierto ? "ABIERTO" : "CERRADO",
                    tipo);

            if (random.nextInt(100) < porcentajeErrores) {
                estropear(t);
            }
            lista.add(t);
        }
        return lista;
    }

    /** Daña un ticket de 7 maneras distintas: cada una prueba una barrera del servidor. */
    private void estropear(TicketEntrada t) {
        Long conPlaca = tipos.stream().filter(id -> !tiposSinPlaca.contains(id)).findFirst().orElse(1L);
        Long sinPlaca = tiposSinPlaca.stream().findFirst().orElse(5L);
        switch (random.nextInt(7)) {
            case 0 -> {                                                // 400 formato de placa
                t.setTipoVehiculoId(conPlaca);
                t.setPlaca("abc-" + String.format("%04d", random.nextInt(10000)));
            }
            case 1 -> t.setHoras(new BigDecimal("30.00"));             // 400 horas fuera de rango
            case 2 -> t.setEstado("PERDIDO");                          // 400 estado inexistente
            case 3 -> t.setTipoVehiculoId(999L);                       // 404 tipo de vehículo
            case 4 -> {                                                // 400 auto sin placa
                t.setTipoVehiculoId(conPlaca);
                t.setPlaca(null);
            }
            case 5 -> {                                                // 400 bicicleta con placa
                t.setTipoVehiculoId(sinPlaca);
                t.setPlaca("PZZ-0001");
            }
            default -> {                                               // 409 regla de negocio
                t.setTipoVehiculoId(conPlaca);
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
