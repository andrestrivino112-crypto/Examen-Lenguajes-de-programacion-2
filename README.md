# Parqueadero: control de tickets

Examen final de Lenguajes de Programación II (ITQ), **Tema 1**.
Módulo web en 3 capas: **Spring Boot 3.5 (Java 21) + PostgreSQL + JWT + REST + SOAP (JAX-WS) + Angular 22**.

| Recurso | URL |
|---|---|
| Front (Angular) | http://localhost:4200 |
| API REST | http://localhost:8080/api/v1/tickets |
| WSDL SOAP | http://localhost:8081/ws/tickets?wsdl |
| Sistema externo (carga masiva SOAP) | `sistema-externo/` → ver [su README](sistema-externo/README.md) |

## Usuarios de prueba

| Usuario | Contraseña | Rol | Puede eliminar |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | Sí (204) |
| `operador` | `operador123` | OPERADOR | No (403) |

El backend crea estos usuarios al arrancar (`UsuarioSeeder`) con la contraseña cifrada con BCrypt.

---

## 1. Cómo levantarlo

### Requisitos
JDK 21, Maven 3.9 o superior, Node 22.22 o superior (o 24.15+ o 26), PostgreSQL 14 o superior.

> Spring Boot 3.5 no soporta JDK 27. Si tu JDK por defecto es más nuevo, usa el 21:
> `export JAVA_HOME=~/.local/share/mise/installs/java/temurin-21` (o el `.mise.toml` incluido).

### Base de datos
```bash
createdb -h localhost -U postgres parqueadero
psql -h localhost -U postgres -d parqueadero -f base.sql   # tabla usuario (proyecto base)
psql -h localhost -U postgres -d parqueadero -f bd.sql     # tablas del módulo + semilla
```
`bd.sql` se puede volver a ejecutar cuando quieras: borra y crea de nuevo las tablas del módulo.

**Opcional: 300 tickets de prueba** (incluye bicicletas sin placa) para probar los filtros con cientos de vehículos:
```bash
psql -h localhost -U postgres -d parqueadero -f datos-masivos.sql
```
Para volver a la semilla de 5 registros (la que pide el examen), ejecuta otra vez `bd.sql`.

### Ver la base en DBeaver
Ya existe la conexión **"Parqueadero (examen LP2)"** (localhost:5432, base `parqueadero`, usuario `postgres`).
Si la creas a mano: *Nueva conexión → PostgreSQL → Host `localhost`, Base `parqueadero`, Usuario `postgres`*.

En *Scripts* está **`Parqueadero-consultas.sql`**, ya asociado a esa conexión (es una copia de `consultas-dbeaver.sql`).
Tiene consultas listas: resumen por tipo, tickets abiertos, búsqueda, comprobación de la regla, últimos tickets (ahí se ven
los que llegan por SOAP), restricciones, triggers y el próximo código que asignará la BD. Ctrl+Enter ejecuta la consulta del cursor.

Qué mirar:
- `Schemas → public → Tables`: `tipo_vehiculo`, `ticket`, `usuario`. Las columnas tienen descripciones (`COMMENT ON`).
- `ticket → pestaña ER Diagram`: muestra la relación FK con `tipo_vehiculo`.
- `Views → v_ticket_detalle`: cada ticket con el nombre del tipo y el valor a pagar.
- `Views → v_resumen_por_tipo`: total, abiertos, cerrados y valor por tipo de vehículo.
- `ticket → pestaña Triggers`: `tg_ticket_codigo` (código automático) y `tg_ticket_placa_segun_tipo`.
- Si no aparece algo nuevo, pulsa **F5** sobre la conexión.

### Backend
```bash
cd backend
mvn spring-boot:run
# credenciales distintas:  DB_USER=... DB_PASSWORD=... mvn spring-boot:run
```

### Frontend
```bash
cd frontend
npm install
npm start          # http://localhost:4200
```

### Frontend: cómo se usa
- **Código automático**: el usuario no escribe el código. La base de datos asigna `TK-000001`, `TK-000002`… al guardar, el
  formulario lo muestra al terminar y después no se puede cambiar.
- **Buscar por código**: en la barra superior, *Ir al ticket*: se escribe `TK-000123` o solo `123` y abre ese ticket
  (usa `GET /api/v1/tickets/codigo/{codigo}`). En el tablero, la búsqueda también acepta código, número o placa.
- **Vehículos sin placa**: al elegir *Bicicleta*, el campo placa se desactiva; se identifica con el código. Para los demás tipos la placa es obligatoria.
- **Modo claro / oscuro**: botón en la barra superior (y en el login). Se recuerda en el navegador; la primera vez sigue al sistema operativo.
- **Tablero por etiquetas** (no es una tabla): los tickets son tarjetas agrupadas por *Estado*, *Tipo*, *Día* o *Provincia*. Cada grupo se puede plegar y muestra 12 tarjetas, con el botón *Mostrar más* para ver el resto.
- **Filtros** (panel izquierdo; se combinan entre sí):
  - búsqueda por placa o código;
  - estado y tipo de vehículo (chips con contador);
  - provincia (letra inicial de la placa);
  - rango de fecha de ingreso, con atajos *Hoy*, *7 días* y *30 días*;
  - rango de horas y de valor a pagar;
  - orden (más reciente, más antiguo, placa, código, mayor valor, más horas).
- Los filtros activos aparecen como etiquetas que se quitan con un clic. Se conservan al ir a editar y volver.
- **Estilo**: terminal de control sin esquinas redondeadas. Colores cálidos (naranja y ámbar) con verde, morado y azul; en modo claro los acentos se oscurecen para que el texto tenga buen contraste.
  Logo propio: escudo hexagonal con una "P" de trazos rectos y una pluma de parqueadero animada (también es el ícono de la pestaña).
- **Tipografía legible**: títulos grandes en Shippori Mincho B1 (estilo "title card"); el resto en **IBM Plex Sans** y los códigos, placas y números en **IBM Plex Mono** (se distinguen 0/O y 1/I). Las tres fuentes están incluidas, así que funciona sin internet.
  La tipografía original de Evangelion (Matisse EB) es comercial y no se incluye. Si está instalada en el equipo, el CSS la usa primero en los títulos.
- **Animaciones con autos**:
  - una carretera con autos bajo la barra superior;
  - una pluma de parqueadero que se levanta al iniciar sesión;
  - las tarjetas entran como autos que se estacionan;
  - un auto que entra a su cajón al guardar;
  - un velocímetro con el porcentaje de tickets abiertos.
  Se desactivan si el sistema operativo pide reducir movimiento.

### Pruebas unitarias
```bash
cd backend && mvn test     # regla de negocio del Service con Mockito
```

---

## 2. Cómo probarlo

### Insomnia / Postman: `colecciones/parqueadero.postman_collection.json`
Se importa tal cual (*Import → From File*): las URL y variables ya vienen puestas; solo hay que tener el backend levantado.
Se importa en Postman o en Insomnia (*Import → From File*).
1. Ejecuta **Login ADMIN** y **Login OPERADOR**: guardan `tokenAdmin` y `tokenOperador` en las variables de la colección.
   En Insomnia, si no se guardan solos, copia el `token` de la respuesta en la variable.
2. Carpeta **1. CRUD**: casos válidos (201 + Location, 200, 204).
3. Carpeta **2. Casos inválidos**: 400, 404, 409, 401 y 403.
4. Carpeta **3. SOAP**: el login SOAP (*iniciarSesion*, guarda el token), consultas SOAP y la carga masiva (con y sin credenciales), por si SoapUI no está disponible.

### SoapUI: `colecciones/parqueadero-soapui-project.xml`
*File → Import Project*. Con el backend levantado, la definición se carga desde `?wsdl`. Incluye:
- **Existente TK-000001**: devuelve los datos reales desde PostgreSQL.
- **Inexistente TK-999999**: devuelve un `SOAP Fault` con el detalle `TicketNoEncontradoFault`.
- **iniciarSesion**: login SOAP con `operador` (devuelve el token) y con clave incorrecta (Fault).
- **registrarTicketsMasivo**: con Basic `operador` (2 registrados, 3 rechazados con su motivo) y sin credenciales (`SOAP Fault`).

Otra opción: *New SOAP Project* → WSDL `http://localhost:8081/ws/tickets?wsdl`.
Los sobres SOAP también están sueltos en `colecciones/soap-consultar-*.xml`:
```bash
curl -X POST http://localhost:8081/ws/tickets -H 'Content-Type: text/xml' -d @colecciones/soap-consultar-existente.xml
```

### Carga masiva SOAP desde el frontend
Inicia sesión en el frontend y pulsa **Carga masiva SOAP** en el tablero. Selecciona un CSV o pega su contenido con
la cabecera `placa,fechaIngreso,horas,estado,tipoVehiculoId`; para bicicletas, deja `placa` vacío. La interfaz envía
hasta 1000 tickets en una sola petición SOAP y muestra los códigos asignados y los rechazos. Usa
`sistema-externo/datos/ejemplo-tickets.csv` para probarlo. En desarrollo, Angular reenvía `/soap` al endpoint
`http://localhost:8081/ws/tickets`; el backend debe estar levantado y el usuario debe tener una sesión activa.

### Guion para la defensa (resultado esperado)
| Qué se pide | Cómo provocarlo |
|---|---|
| Crear, editar y eliminar desde el front | Entra como `admin`, ve a *+ Nuevo ticket*, luego *Editar* y luego *Eliminar* |
| **400** | En Postman: *400 · Bean Validation*. En el front, Guardar queda deshabilitado mientras haya errores |
| **409** | En el front: crea un ticket ABIERTO con la placa `PBA-1234` o `GYE-4321` (ya tienen uno ABIERTO) |
| Código automático | Crea un ticket: el aviso final muestra el código asignado. Búscalo con *Ir al ticket* escribiendo solo el número |
| Bicicleta sin placa | En el front, elige *Bicicleta*: la placa se desactiva. En Postman: *400 · Bicicleta con placa* y *400 · Automóvil sin placa* |
| **401** | En Postman: *401 · Sin token* (o borra el token en el front: te envía al login) |
| **403** | Entra al front como `operador` y pulsa *Eliminar*: el back responde 403 y el front muestra el mensaje |
| SOAP con datos reales | En SoapUI: *Existente TK-000001* |
| Carga masiva SOAP | `sistema-externo`: `java -jar target/cliente-soap-tickets.jar --csv datos/ejemplo-tickets.csv` |
| SOAP Fault | En SoapUI: *Inexistente TK-999999* |

---

## 3. API REST

Todas las rutas exigen `Authorization: Bearer <token>` salvo el login.

| Método | Ruta | Éxito | Errores |
|---|---|---|---|
| POST | `/api/v1/auth/login` | 200 `{token, rol…}` | 400, 401, **429** tras 5 fallos seguidos |
| GET | `/api/v1/tickets` | 200 | 401 |
| GET | `/api/v1/tickets/{id}` | 200 | 400, 401, 404 |
| GET | `/api/v1/tickets/codigo/{codigo}` | 200 (`TK-000123`, `tk-123` o `123`) | 400, 401, 404 |
| POST | `/api/v1/tickets` | **201 + Location** | 400, 401, 404, 409 |
| PUT | `/api/v1/tickets/{id}` | 200 | 400, 401, 404, 409 |
| DELETE | `/api/v1/tickets/{id}` | **204** | 401, **403 si no es ADMIN**, 404 |
| GET | `/api/v1/tipos-vehiculo` | 200 (para el select) | 401 |

Cuerpo de POST y PUT (sin `codigo`: lo genera la base de datos y viene en la respuesta):
```json
{ "placa": "ABC-1234", "fechaIngreso": "2026-12-15T09:00:00",
  "horas": 1.5, "estado": "ABIERTO", "tipoVehiculoId": 1 }
```
Para una bicicleta, `placa` se omite (o va `null`). Un campo que no existe en el DTO, como `codigo`, responde **400**.
Todos los errores usan el mismo `ApiError`:
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Hay campos con errores de validación.",
  "path": "/api/v1/tickets", "errores": { "placa": "La placa debe tener el formato AAA-1234 (mayúsculas)" } }
```

## 4. SOAP
Namespace `http://parqueadero.itq.edu.ec/soap`. Las dos operaciones usan los **mismos** servicios que REST.
- `iniciarSesion(usuario, clave)`: **login por SOAP (JAX-WS)**. Usa el mismo `AuthService` que `POST /api/v1/auth/login`
  (BCrypt, límite de intentos) y devuelve el mismo token JWT (un JWS firmado con HMAC-SHA256), válido como
  `Authorization: Bearer` en REST y en SOAP. Credenciales malas → `CargaMasivaFault` `NO_AUTENTICADO`.
- `consultarTicketPorCodigo(codigo)`: pública. Llama a `TicketService.buscarPorCodigo()`. Si el código no existe,
  lanza `TicketNoEncontradoFault` (`@WebFault`) y JAX-WS lo convierte en un SOAP Fault.
- `registrarTicketsMasivo(ticket[])`: carga masiva desde otro sistema. Exige la cabecera HTTP `Authorization`
  (Basic usuario:clave o Bearer JWT). Hasta 1000 tickets por petición; cada uno pasa por Bean Validation, las reglas del
  Service y las restricciones de la BD **en su propia transacción**, así un ticket rechazado no deshace los demás.
  La respuesta trae `registrados`, `rechazados` y, por ticket, el código asignado o el motivo del rechazo (400/404/409).
  Sin credenciales o con más de 1000 tickets, responde un `CargaMasivaFault`.

### Sistema externo
`sistema-externo/` es otra aplicación Java (no comparte código con el backend): su cliente SOAP lo genera **wsimport**
a partir del WSDL. Genera tickets aleatorios o lee un CSV y los envía por lotes:
```bash
cd sistema-externo && mvn package
java -jar target/cliente-soap-tickets.jar --generar 500 --errores 5
java -jar target/cliente-soap-tickets.jar --csv datos/ejemplo-tickets.csv
```
Detalles y todas las opciones en [sistema-externo/README.md](sistema-externo/README.md).

## 5. Seguridad y validación
| Dónde | Qué protege |
|---|---|
| JWT | Firmado con HMAC-SHA256; se exige emisor, firma, vencimiento y un rol válido. Un token alterado responde 401 |
| Roles | `DELETE` solo ADMIN (403 para OPERADOR) |
| Login | Máximo 5 intentos fallidos seguidos por usuario; después, 429 durante 5 minutos (también para el Basic de SOAP) |
| Sin redirecciones | La API nunca redirige: sin sesión responde 401/403 en JSON. `Location` es relativa (`/api/v1/tickets/7`), no usa la cabecera `Host` |
| Cabeceras | `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`, `X-Frame-Options: DENY`, `X-Content-Type-Options`, `Referrer-Policy: no-referrer` |
| JSON estricto | Campos desconocidos → 400. Errores sin trazas internas |
| SOAP | No resuelve entidades externas (XXE). Lote limitado a 1000 |
| CORS | Solo `http://localhost:4200`, sin cookies |
| Front: rutas | `canMatch` en todas las rutas del módulo: sin sesión vigente no se cargan. `/tickets/:id/editar` solo con id numérico. Sin parámetros "volver a" (no hay redirección abierta) |
| Front: sesión | Solo se guarda el token, en `sessionStorage` (se borra al cerrar el navegador). Usuario, rol y vencimiento se leen del propio token; al vencer, se cierra sesión sola |
| Front: token | El interceptor solo envía el token al backend propio |
| BD | Código generado por trigger (no se puede elegir ni cambiar), `CHECK`, `UNIQUE`, FK, índice único parcial y trigger de placa según el tipo |

---

## 6. Arquitectura

```
backend/src/main/java/ec/edu/itq/parqueadero/
├── common/                      transversal
│   ├── web/ApiError             formato único de error
│   └── exception/               Validacion (400), RecursoNoEncontrado (404), ReglaNegocio (409), DemasiadosIntentos (429), GlobalExceptionHandler
├── security/                    proyecto base: login JWT
│   ├── auth/                    Usuario, AuthController, AuthService, UsuarioDetailsService, UsuarioSeeder, LimiteIntentos
│   ├── jwt/                     JwtService (firma/valida), JwtAuthFilter (lee el Bearer)
│   ├── config/                  SecurityConfig (reglas por rol, CORS, cabeceras), SecurityErrorHandler (401/403 JSON)
│   └── soap/                    SoapAutenticador (Basic o Bearer en la carga masiva SOAP)
└── ticket/                      ← MÓDULO DEL EXAMEN
    ├── controller/              PRESENTACIÓN: TicketController, TipoVehiculoController (delgados)
    ├── soap/                    PRESENTACIÓN: TicketSoapEndpoint (@WebService: consulta y carga masiva), Faults, SoapConfig
    ├── dto/                     TicketRequest (Bean Validation), TicketResponse, TipoVehiculoResponse
    ├── mapper/                  TicketMapper (entidad ↔ DTO)
    ├── service/                 NEGOCIO: TicketService + TicketServiceImpl (reglas, @Transactional), CargaMasivaService
    ├── repository/              DATOS: TicketRepository, TipoVehiculoRepository (Spring Data JPA)
    └── model/                   Ticket, TipoVehiculo, EstadoTicket

frontend/src/app/
├── core/                        auth (sesión leída del JWT, interceptor, guards canMatch), tema (claro/oscuro), ApiError
└── features/
    ├── login/
    └── tickets/                 data/ (servicios HTTP y ticket-filtros.ts: filtros, orden y agrupación como funciones puras),
                                 ticket-list/ (tablero), ticket-form/ (formulario reactivo)
shared/                          logo, auto (SVG animado), medidor, buscar-codigo, tema-boton

sistema-externo/                 cliente SOAP independiente (wsimport) para la carga masiva
```

### Tres capas
1. **Presentación** (`controller`, `soap`): recibe HTTP o SOAP, valida el DTO con `@Valid` y delega. No tiene reglas de negocio ni usa el Repository.
2. **Negocio** (`service`): reglas del tema, transacciones y la decisión de 404 o 409.
3. **Datos** (`repository`): acceso a PostgreSQL con Spring Data JPA (consultas preparadas, pool HikariCP).

### SOLID en el código
| Principio | Dónde |
|---|---|
| **S**: responsabilidad única | El Controller solo atiende HTTP, el Service solo tiene reglas, el Mapper solo convierte y `GlobalExceptionHandler` solo traduce errores |
| **O**: abierto/cerrado | Para agregar otra entrada (SOAP) no se modificó el Service: se agregó `TicketSoapEndpoint` |
| **L**: sustitución de Liskov | Cualquier implementación de `TicketService` sirve. En la prueba unitaria se usa con repositorios simulados |
| **I**: segregación de interfaces | `TicketService` y `TipoVehiculoService` son interfaces pequeñas y separadas. `AuthService` es aparte |
| **D**: inversión de dependencias | REST y SOAP dependen de la interfaz `TicketService`, inyectada por constructor |

### Reglas de negocio: tres barreras
*Una misma placa no puede tener dos tickets ABIERTO al mismo tiempo* (409).
*La placa depende del tipo de vehículo*: obligatoria si `requiere_placa`, prohibida si no (bicicleta) → 400 en el campo `placa`.
1. **Front**: validaciones de formato y rango; el campo placa se activa o desactiva según el tipo. Guardar queda deshabilitado mientras haya errores.
2. **Back, Service**: `existsByPlacaAndEstado` al crear y `existsByPlacaAndEstadoAndIdNot` al editar → `ReglaNegocioException` → **409**; placa según el tipo → `ValidacionException` → **400**.
3. **BD**: índice único parcial `ux_ticket_placa_abierto ON ticket(placa) WHERE estado='ABIERTO'`.
   Si dos peticiones llegan a la vez y ambas pasan el paso 2, PostgreSQL rechaza la segunda y el handler la traduce a **409**, no a 500.
   Se probó con 8 POST simultáneos: el resultado fue un 201 y siete 409.
   La placa según el tipo la vigila el trigger `tg_ticket_placa_segun_tipo` (un `CHECK` no puede leer otra tabla).

### Base de datos (`bd.sql`)
- `tipo_vehiculo(id, nombre UNIQUE, tarifa_hora NUMERIC(10,2) CHECK > 0, requiere_placa BOOLEAN)`
- `ticket(id, codigo UNIQUE CHECK '^TK-[0-9]{6,}$', placa NULL o CHECK '^[A-Z]{3}-[0-9]{4}$', fecha_ingreso TIMESTAMP, horas NUMERIC(5,2) CHECK 0..24, estado CHECK ABIERTO/CERRADO, tipo_vehiculo_id FK)`
- Código automático: secuencia `ticket_codigo_seq` + trigger `tg_ticket_codigo` (`TK-000001`…). El código no se puede cambiar.
- Las PK son `BIGINT GENERATED ALWAYS AS IDENTITY`. La semilla tiene 5 registros por tabla.
