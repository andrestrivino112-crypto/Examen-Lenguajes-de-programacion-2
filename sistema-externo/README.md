# Sistema externo: carga masiva de tickets por SOAP

Aplicación **independiente** del parqueadero: simula el sistema de garitas de otra sede que envía sus tickets
al servidor central. No comparte código con el backend; solo conoce el **contrato WSDL**, y su cliente SOAP lo genera
**wsimport** (`jaxws-maven-plugin`) a partir de `src/main/resources/wsdl/`.

```
sistema-externo ──SOAP (HTTP + Basic/Bearer)──▶ http://localhost:8081/ws/tickets
   registrarTicketsMasivo(ticket[])  →  TicketService.crear() (mismas validaciones y regla 409)  →  PostgreSQL
```

## Compilar
```bash
cd sistema-externo
mvn package          # ejecuta wsimport, compila y crea target/cliente-soap-tickets.jar
```
Requiere JDK 21 (lo fija `.mise.toml`). El backend **no** necesita estar levantado para compilar, porque el WSDL está guardado en el proyecto.

## Usar (con el backend levantado)
```bash
# 500 tickets aleatorios en lotes de 100 (el servidor les asigna el código)
java -jar target/cliente-soap-tickets.jar --generar 500

# 1000 tickets, 5 % inválidos a propósito, lotes de 200 y reporte CSV de cada ticket
java -jar target/cliente-soap-tickets.jar --generar 1000 --errores 5 --lote 200 --reporte reporte.csv

# desde un archivo CSV (8 válidos, 2 de ellos bicicletas sin placa, y 8 inválidos, uno por cada tipo de error)
java -jar target/cliente-soap-tickets.jar --csv datos/ejemplo-tickets.csv

# consultar un ticket (también acepta solo el número: --consultar 20)
java -jar target/cliente-soap-tickets.jar --consultar TK-000020

# ver todas las opciones
java -jar target/cliente-soap-tickets.jar --ayuda
```

El sistema externo **no envía códigos**: el servidor asigna a cada ticket el siguiente (`TK-000306`, `TK-000307`…) y
los devuelve en la respuesta; al final se muestra el rango asignado. Los tipos sin placa (`--sin-placa 5`, Bicicleta por
defecto) se envían sin placa.

CSV: cabecera `placa,fechaIngreso,horas,estado,tipoVehiculoId`; la placa va vacía para las bicicletas y las líneas que empiezan con `#` se ignoran.

## Autenticación
La operación de carga **exige credenciales** (la consulta por código es pública):
- **Basic** (por defecto): `--usuario operador --clave operador123`. JAX-WS envía la cabecera `Authorization: Basic …`.
- **Bearer JWT**: `--token <jwt>`, con el mismo token que entrega `POST /api/v1/auth/login`.

Sin credenciales, o con credenciales incorrectas, el servidor responde un **SOAP Fault** `CargaMasivaFault` de tipo `NO_AUTENTICADO`
y no registra nada.

## Qué responde el servidor
Por cada lote: `recibidos`, `registrados`, `rechazados`, `milisegundos` y un `item` por ticket con su `indice`, si quedó `registrado`, el `codigo` y el `id` asignados o el `error`:

| Error | Ejemplo |
|---|---|
| `400` Bean Validation | placa `pii-5009`, horas `30`, código `X` |
| `400` formato | estado `PERDIDO`, fecha `ayer` |
| `404` | `tipoVehiculoId` 999 |
| `400` placa según el tipo | automóvil sin placa, bicicleta con placa |
| `409` regla de negocio | placa `PBA-1234`, que ya tiene un ticket ABIERTO |

Cada ticket se guarda en su propia transacción: un ticket rechazado **no** deshace los demás del lote.
Máximo 1000 tickets por petición; si se envían más, el lote completo se rechaza con un Fault `LOTE_INVALIDO`.
Tras 5 claves incorrectas seguidas, el usuario queda bloqueado 5 minutos (Fault `DEMASIADOS_INTENTOS`).

## Si cambia el WSDL del servidor
```bash
curl -s "http://localhost:8081/ws/tickets?wsdl" \
  | sed 's#schemaLocation="http://localhost:8081/ws/tickets?xsd=1"#schemaLocation="TicketSoapService_schema1.xsd"#' \
  > src/main/resources/wsdl/TicketSoapService.wsdl
curl -s "http://localhost:8081/ws/tickets?xsd=1" > src/main/resources/wsdl/TicketSoapService_schema1.xsd
mvn package
```

## Estructura
```
src/main/java/ec/edu/itq/externo/
├── ClienteCargaMasiva.java      programa principal: opciones, lotes y reporte
├── fuente/                      de dónde salen los tickets (interfaz FuenteTickets)
│   ├── GeneradorAleatorio.java  placas ecuatorianas, bicicletas sin placa, fechas de las últimas 72 h, 7 tipos de error
│   └── LectorCsv.java           CSV: placa,fechaIngreso,horas,estado,tipoVehiculoId
└── envio/EnviadorSoap.java      puerto wsimport + URL, credenciales y tiempos de espera
target/generated-sources/wsimport/ec/edu/itq/externo/soap/   ← clases generadas por wsimport
```
