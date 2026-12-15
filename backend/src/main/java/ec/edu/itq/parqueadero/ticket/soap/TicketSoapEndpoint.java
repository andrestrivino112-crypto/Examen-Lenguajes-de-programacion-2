package ec.edu.itq.parqueadero.ticket.soap;

import ec.edu.itq.parqueadero.common.exception.DemasiadosIntentosException;
import ec.edu.itq.parqueadero.common.exception.RecursoNoEncontradoException;
import ec.edu.itq.parqueadero.security.auth.AuthService;
import ec.edu.itq.parqueadero.security.auth.LoginRequest;
import ec.edu.itq.parqueadero.security.auth.LoginResponse;
import ec.edu.itq.parqueadero.security.soap.SoapAutenticador;
import ec.edu.itq.parqueadero.ticket.dto.ResultadoCarga;
import ec.edu.itq.parqueadero.ticket.dto.TicketRequest;
import ec.edu.itq.parqueadero.ticket.dto.TicketResponse;
import ec.edu.itq.parqueadero.ticket.model.EstadoTicket;
import ec.edu.itq.parqueadero.ticket.service.CargaMasivaService;
import ec.edu.itq.parqueadero.ticket.service.TicketService;
import jakarta.annotation.Resource;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.xml.ws.WebServiceContext;
import jakarta.xml.ws.handler.MessageContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Servicio SOAP (JAX-WS). Es otra puerta de entrada de la capa de presentación:
 * llama a los MISMOS servicios que usa el REST, por eso no duplica lógica.
 * WSDL: http://localhost:8081/ws/tickets?wsdl
 *
 * No es un bean de Spring (lo crea SoapConfig) porque JAX-WS es quien inyecta el @Resource
 * WebServiceContext, del que se leen las cabeceras HTTP para autenticar.
 */
@WebService(
        name = "TicketSoapPort",
        serviceName = "TicketSoapService",
        portName = "TicketSoapPort",
        targetNamespace = TicketSoapEndpoint.NAMESPACE)
public class TicketSoapEndpoint {

    public static final String NAMESPACE = "http://parqueadero.itq.edu.ec/soap";

    private static final Logger log = LoggerFactory.getLogger(TicketSoapEndpoint.class);

    private final TicketService ticketService;
    private final CargaMasivaService cargaMasivaService;
    private final SoapAutenticador autenticador;
    private final AuthService authService;

    @Resource
    private WebServiceContext contexto;

    public TicketSoapEndpoint(TicketService ticketService, CargaMasivaService cargaMasivaService,
                              SoapAutenticador autenticador, AuthService authService) {
        this.authService = authService;
        this.ticketService = ticketService;
        this.cargaMasivaService = cargaMasivaService;
        this.autenticador = autenticador;
    }

    /**
     * Login por SOAP: el mismo AuthService que usa REST (BCrypt, límite de intentos, JWT firmado con
     * HMAC-SHA256). El token devuelto sirve como "Authorization: Bearer" en REST y en SOAP.
     */
    @WebMethod(operationName = "iniciarSesion")
    @WebResult(name = "sesion")
    public SesionSoap iniciarSesion(@WebParam(name = "usuario") String usuario, @WebParam(name = "clave") String clave)
            throws CargaMasivaFault {
        if (usuario == null || usuario.isBlank() || clave == null || clave.isEmpty()
                || usuario.length() > 50 || clave.length() > 72) {
            throw falla("NO_AUTENTICADO", "Usuario y clave son obligatorios (máximo 50 y 72 caracteres).");
        }
        try {
            LoginResponse r = authService.login(new LoginRequest(usuario, clave));
            return new SesionSoap(r.token(), r.tipo(), r.username(), r.rol(), r.expiraEnSegundos());
        } catch (AuthenticationException ex) {
            throw falla("NO_AUTENTICADO", "Usuario o contraseña incorrectos.");
        } catch (DemasiadosIntentosException ex) {
            throw falla("DEMASIADOS_INTENTOS", ex.getMessage());
        }
    }

    /** Consulta pública (RF5): datos reales o SOAP Fault si el código no existe. */
    @WebMethod(operationName = "consultarTicketPorCodigo")
    @WebResult(name = "ticket")
    public TicketSoap consultarTicketPorCodigo(@WebParam(name = "codigo") String codigo)
            throws TicketNoEncontradoFault {
        try {
            return toSoap(ticketService.buscarPorCodigo(codigo));
        } catch (RecursoNoEncontradoException e) {
            throw new TicketNoEncontradoFault(e.getMessage(), new TicketFaultInfo(codigo, e.getMessage()));
        }
    }

    /**
     * Carga masiva desde un sistema externo. Requiere cabecera HTTP Authorization (Basic o Bearer).
     * Cada ticket se valida y registra por separado: el resultado indica cuáles entraron y por qué
     * se rechazó cada uno de los demás.
     */
    @WebMethod(operationName = "registrarTicketsMasivo")
    @WebResult(name = "resultado")
    public ResultadoCargaSoap registrarTicketsMasivo(@WebParam(name = "ticket") List<TicketSoapEntrada> tickets)
            throws CargaMasivaFault {
        String usuario = autenticar();
        if (tickets == null || tickets.isEmpty()) {
            throw falla("LOTE_INVALIDO", "El lote no trae tickets.");
        }
        if (tickets.size() > CargaMasivaService.MAXIMO_POR_LOTE) {
            throw falla("LOTE_INVALIDO", "Máximo " + CargaMasivaService.MAXIMO_POR_LOTE
                    + " tickets por petición; se recibieron " + tickets.size() + ".");
        }

        long inicio = System.currentTimeMillis();
        List<ResultadoItemSoap> detalle = new ArrayList<>(tickets.size());
        for (int i = 0; i < tickets.size(); i++) {
            detalle.add(procesar(i, tickets.get(i)));
        }
        ResultadoCargaSoap resultado = new ResultadoCargaSoap(usuario, detalle, System.currentTimeMillis() - inicio);
        log.info("Carga masiva SOAP de '{}': {} recibidos, {} registrados, {} rechazados ({} ms)", usuario,
                resultado.getRecibidos(), resultado.getRegistrados(), resultado.getRechazados(), resultado.getMilisegundos());
        return resultado;
    }

    // ----------------- auxiliares -----------------

    /** Convierte el XML recibido al mismo DTO que usa REST; los errores de formato rechazan solo ese ticket. */
    private ResultadoItemSoap procesar(int indice, TicketSoapEntrada e) {
        if (e == null) {
            return new ResultadoItemSoap(indice, null, null, false, null, "400 Ticket vacío.");
        }
        LocalDateTime fecha;
        EstadoTicket estado;
        try {
            fecha = e.getFechaIngreso() == null ? null : LocalDateTime.parse(e.getFechaIngreso().trim());
        } catch (DateTimeParseException ex) {
            return rechazo(indice, e, "400 fechaIngreso: use el formato 2026-12-15T09:30:00");
        }
        try {
            estado = e.getEstado() == null ? null : EstadoTicket.valueOf(e.getEstado().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return rechazo(indice, e, "400 estado: debe ser ABIERTO o CERRADO");
        }
        TicketRequest req = new TicketRequest(recortar(e.getPlaca()), fecha, e.getHoras(), estado,
                e.getTipoVehiculoId());
        ResultadoCarga r = cargaMasivaService.registrar(indice, req);
        return new ResultadoItemSoap(r.indice(), r.codigo(), r.placa(), r.registrado(), r.id(), r.error());
    }

    private String autenticar() throws CargaMasivaFault {
        try {
            @SuppressWarnings("unchecked")
            Map<String, List<String>> cabeceras =
                    (Map<String, List<String>>) contexto.getMessageContext().get(MessageContext.HTTP_REQUEST_HEADERS);
            return autenticador.autenticar(cabeceras);
        } catch (AuthenticationException ex) {
            throw falla("NO_AUTENTICADO", "Credenciales inválidas: " + ex.getMessage());
        } catch (DemasiadosIntentosException ex) {
            throw falla("DEMASIADOS_INTENTOS", ex.getMessage());
        }
    }

    private CargaMasivaFault falla(String tipo, String mensaje) {
        return new CargaMasivaFault(mensaje, new ErrorSoapInfo(tipo, mensaje));
    }

    private ResultadoItemSoap rechazo(int indice, TicketSoapEntrada e, String error) {
        return new ResultadoItemSoap(indice, null, e.getPlaca(), false, null, error);
    }

    /** Quita espacios; una placa vacía equivale a "sin placa" (bicicleta). */
    private String recortar(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private TicketSoap toSoap(TicketResponse t) {
        return new TicketSoap(t.id(), t.codigo(), t.placa(), t.fechaIngreso().toString(), t.horas(),
                t.estado().name(), t.tipoVehiculoNombre(), t.tarifaHora(), t.valorPagar());
    }
}
