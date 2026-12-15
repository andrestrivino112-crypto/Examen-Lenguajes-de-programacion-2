package ec.edu.itq.parqueadero.ticket.soap;

import ec.edu.itq.parqueadero.security.auth.AuthService;
import ec.edu.itq.parqueadero.security.soap.SoapAutenticador;
import ec.edu.itq.parqueadero.ticket.service.CargaMasivaService;
import ec.edu.itq.parqueadero.ticket.service.TicketService;
import jakarta.annotation.PreDestroy;
import jakarta.xml.ws.Endpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/** Publica el endpoint JAX-WS cuando arranca Spring y lo detiene al apagarse. */
@Configuration
public class SoapConfig {

    private static final Logger log = LoggerFactory.getLogger(SoapConfig.class);

    private final ExecutorService soapExecutor = Executors.newFixedThreadPool(4, hilosConClassLoaderDeSpring());

    @Bean(destroyMethod = "stop")
    public Endpoint ticketSoapPublicado(TicketService ticketService, CargaMasivaService cargaMasivaService,
                                        SoapAutenticador autenticador, AuthService authService,
                                        @Value("${app.soap.url}") String url) {
        // Se crea con "new" (no como @Component) para que JAX-WS inyecte el WebServiceContext
        TicketSoapEndpoint endpoint = new TicketSoapEndpoint(ticketService, cargaMasivaService, autenticador, authService);
        Endpoint publicado = Endpoint.create(endpoint);
        publicado.setExecutor(soapExecutor);
        publicado.publish(url);
        log.info("SOAP publicado. WSDL: {}?wsdl", url);
        return publicado;
    }

    @PreDestroy
    void detenerHilos() {
        soapExecutor.shutdown();
    }

    /**
     * Los hilos del servidor HTTP de JAX-WS usan por defecto el classloader del sistema, que en el
     * JAR ejecutable de Spring Boot no ve las librerías internas (jaxb-runtime). Sin esto, el SOAP
     * Fault fallaba con "Implementation of Jakarta XML Binding-API has not been found".
     */
    private static ThreadFactory hilosConClassLoaderDeSpring() {
        ClassLoader classLoader = SoapConfig.class.getClassLoader();
        AtomicInteger contador = new AtomicInteger();
        return tarea -> {
            Thread hilo = new Thread(tarea, "soap-" + contador.incrementAndGet());
            hilo.setContextClassLoader(classLoader);
            hilo.setDaemon(true);
            return hilo;
        };
    }
}
