package ec.edu.itq.externo.envio;

import ec.edu.itq.externo.soap.CargaMasivaFault;
import ec.edu.itq.externo.soap.ResultadoCarga;
import ec.edu.itq.externo.soap.Ticket;
import ec.edu.itq.externo.soap.TicketEntrada;
import ec.edu.itq.externo.soap.TicketNoEncontradoFault;
import ec.edu.itq.externo.soap.TicketSoapPort;
import ec.edu.itq.externo.soap.TicketSoapService;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.handler.MessageContext;

import java.util.List;
import java.util.Map;

/**
 * Envuelve el puerto generado por wsimport: dirección del servidor, credenciales y tiempos de espera.
 * El WSDL se lee del classpath (copia local), así que solo se contacta al servidor al enviar.
 */
public class EnviadorSoap {

    private final TicketSoapPort puerto;

    public EnviadorSoap(String url, String usuario, String clave, String token) {
        this.puerto = new TicketSoapService().getTicketSoapPort();
        Map<String, Object> ctx = ((BindingProvider) puerto).getRequestContext();
        ctx.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, url);
        ctx.put("com.sun.xml.ws.connect.timeout", 10_000);
        ctx.put("com.sun.xml.ws.request.timeout", 120_000);
        if (token != null) {
            // Bearer JWT (el mismo que entrega POST /api/v1/auth/login)
            ctx.put(MessageContext.HTTP_REQUEST_HEADERS, Map.of("Authorization", List.of("Bearer " + token)));
        } else if (usuario != null) {
            // HTTP Basic: JAX-WS agrega la cabecera Authorization automáticamente
            ctx.put(BindingProvider.USERNAME_PROPERTY, usuario);
            ctx.put(BindingProvider.PASSWORD_PROPERTY, clave);
        }
    }

    public ResultadoCarga enviarLote(List<TicketEntrada> lote) throws CargaMasivaFault {
        return puerto.registrarTicketsMasivo(lote);
    }

    public Ticket consultar(String codigo) throws TicketNoEncontradoFault {
        return puerto.consultarTicketPorCodigo(codigo);
    }
}
