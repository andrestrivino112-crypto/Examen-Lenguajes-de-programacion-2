# Parqueadero: control de tickets

Examen final de Lenguajes de Programación II (ITQ), **Tema 1**.
Módulo web en 3 capas: **Spring Boot 3.5 (Java 21) + PostgreSQL + JWT + REST + SOAP (JAX-WS) + Angular 22**.

| Recurso | URL |
|---|---|
| Front (Angular) | http://localhost:4200 |
| API REST | http://localhost:8080/api/v1/tickets |
| WSDL SOAP | http://localhost:8081/ws/tickets?wsdl |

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

**Opcional: 300 tickets de prueba** para probar los filtros con cientos de autos:
```bash
psql -h localhost -U postgres -d parqueadero -f datos-masivos.sql
```
Para volver a la semilla de 5 registros (la que pide el examen), ejecuta otra vez `bd.sql`.

### Ver la base en DBeaver
Ya existe la conexión **"Parqueadero (examen LP2)"** (localhost:5432, base `parqueadero`, usuario `postgres`).
Si la creas a mano: *Nueva conexión → PostgreSQL → Host `localhost`, Base `parqueadero`, Usuario `postgres`*.

Qué mirar:
- `Schemas → public → Tables`: `tipo_vehiculo`, `ticket`, `usuario`. Las columnas tienen descripciones (`COMMENT ON`).
- `ticket → pestaña ER Diagram`: muestra la relación FK con `tipo_vehiculo`.
- `Views → v_ticket_detalle`: cada ticket con el nombre del tipo y el valor a pagar.
- `Views → v_resumen_por_tipo`: total, abiertos, cerrados y valor por tipo de vehículo.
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
- **Tablero por etiquetas** (no es una tabla): los tickets son tarjetas agrupadas por *Estado*, *Tipo*, *Día* o *Provincia*. Cada grupo se puede plegar y muestra 12 tarjetas, con el botón *Mostrar más* para ver el resto.
- **Filtros** (panel izquierdo; se combinan entre sí):
  - búsqueda por placa o código;
  - estado y tipo de vehículo (chips con contador);
  - provincia (letra inicial de la placa);
  - rango de fecha de ingreso, con atajos *Hoy*, *7 días* y *30 días*;
  - rango de horas y de valor a pagar;
  - orden (más reciente, más antiguo, placa, código, mayor valor, más horas).
- Los filtros activos aparecen como etiquetas que se quitan con un clic. Se conservan al ir a editar y volver.
- **Estilo**: terminal de control oscura sin esquinas redondeadas. Colores cálidos (naranja y ámbar) con verde, morado y azul. Títulos en Shippori Mincho B1 y datos en Share Tech Mono; las dos fuentes están incluidas, así que funciona sin internet.
  La tipografía original de Evangelion (Matisse EB) es comercial y no se incluye. Si está instalada en el equipo, el CSS la usa primero.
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
Se importa en Postman o en Insomnia (*Import → From File*).
1. Ejecuta **Login ADMIN** y **Login OPERADOR**: guardan `tokenAdmin` y `tokenOperador` en las variables de la colección.
   En Insomnia, si no se guardan solos, copia el `token` de la respuesta en la variable.
2. Carpeta **1. CRUD**: casos válidos (201 + Location, 200, 204).
3. Carpeta **2. Casos inválidos**: 400, 404, 409, 401 y 403.
4. Carpeta **3. SOAP**: las mismas consultas SOAP, por si SoapUI no está disponible.

### SoapUI: `colecciones/parqueadero-soapui-project.xml`
*File → Import Project*. Con el backend levantado, la definición se carga desde `?wsdl`. Incluye dos peticiones:
- **Existente TK-0001**: devuelve los datos reales desde PostgreSQL.
- **Inexistente TK-9999**: devuelve un `SOAP Fault` con el detalle `TicketNoEncontradoFault`.

Otra opción: *New SOAP Project* → WSDL `http://localhost:8081/ws/tickets?wsdl`.
Los sobres SOAP también están sueltos en `colecciones/soap-consultar-*.xml`:
```bash
curl -X POST http://localhost:8081/ws/tickets -H 'Content-Type: text/xml' -d @colecciones/soap-consultar-existente.xml
```

### Guion para la defensa (resultado esperado)
| Qué se pide | Cómo provocarlo |
|---|---|
| Crear, editar y eliminar desde el front | Entra como `admin`, ve a *+ Nuevo ticket*, luego *Editar* y luego *Eliminar* |
| **400** | En Postman: *400 · Bean Validation*. En el front, Guardar queda deshabilitado mientras haya errores |
| **409** | En el front: crea un ticket ABIERTO con la placa `PBA-1234` o `GYE-4321` (ya tienen uno ABIERTO) |
| **401** | En Postman: *401 · Sin token* (o borra el token en el front: te envía al login) |
| **403** | Entra al front como `operador` y pulsa *Eliminar*: el back responde 403 y el front muestra el mensaje |
| SOAP con datos reales | En SoapUI: *Existente TK-0001* |
| SOAP Fault | En SoapUI: *Inexistente TK-9999* |

---

## 3. API REST

Todas las rutas exigen `Authorization: Bearer <token>` salvo el login.

| Método | Ruta | Éxito | Errores |
|---|---|---|---|
| POST | `/api/v1/auth/login` | 200 `{token, rol…}` | 400, 401 |
| GET | `/api/v1/tickets` | 200 | 401 |
| GET | `/api/v1/tickets/{id}` | 200 | 400, 401, 404 |
| POST | `/api/v1/tickets` | **201 + Location** | 400, 401, 404, 409 |
| PUT | `/api/v1/tickets/{id}` | 200 | 400, 401, 404, 409 |
| DELETE | `/api/v1/tickets/{id}` | **204** | 401, **403 si no es ADMIN**, 404 |
| GET | `/api/v1/tipos-vehiculo` | 200 (para el select) | 401 |

Cuerpo de POST y PUT:
```json
{ "codigo": "TK-0006", "placa": "ABC-1234", "fechaIngreso": "2026-12-15T09:00:00",
  "horas": 1.5, "estado": "ABIERTO", "tipoVehiculoId": 1 }
```
Todos los errores usan el mismo `ApiError`:
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Hay campos con errores de validación.",
  "path": "/api/v1/tickets", "errores": { "placa": "La placa debe tener el formato AAA-1234 (mayúsculas)" } }
```

## 4. SOAP
- Operación: `consultarTicketPorCodigo(codigo)`. Namespace `http://parqueadero.itq.edu.ec/soap`.
- Llama al **mismo** `TicketService.buscarPorCodigo()` que usa REST.
- Si el código no existe, lanza `TicketNoEncontradoFault` (`@WebFault`). JAX-WS lo convierte en un SOAP Fault.

---

## 5. Arquitectura

```
backend/src/main/java/ec/edu/itq/parqueadero/
├── common/                      transversal
│   ├── web/ApiError             formato único de error
│   └── exception/               RecursoNoEncontrado (404), ReglaNegocio (409), GlobalExceptionHandler
├── security/                    proyecto base: login JWT
│   ├── auth/                    Usuario, AuthController, AuthService, UsuarioDetailsService, UsuarioSeeder
│   ├── jwt/                     JwtService (firma/valida), JwtAuthFilter (lee el Bearer)
│   └── config/                  SecurityConfig (reglas por rol, CORS), SecurityErrorHandler (401/403 JSON)
└── ticket/                      ← MÓDULO DEL EXAMEN
    ├── controller/              PRESENTACIÓN: TicketController, TipoVehiculoController (delgados)
    ├── soap/                    PRESENTACIÓN: TicketSoapEndpoint (@WebService), Fault, SoapConfig
    ├── dto/                     TicketRequest (Bean Validation), TicketResponse, TipoVehiculoResponse
    ├── mapper/                  TicketMapper (entidad ↔ DTO)
    ├── service/                 NEGOCIO: TicketService (interfaz) + TicketServiceImpl (regla 409, @Transactional)
    ├── repository/              DATOS: TicketRepository, TipoVehiculoRepository (Spring Data JPA)
    └── model/                   Ticket, TipoVehiculo, EstadoTicket

frontend/src/app/
├── core/                        auth.service (sesión JWT), auth.interceptor (Bearer + 401), auth.guard, ApiError
└── features/
    ├── login/
    └── tickets/                 data/ (servicios HTTP y ticket-filtros.ts: filtros, orden y agrupación como funciones puras),
                                 ticket-list/ (tablero), ticket-form/ (formulario reactivo)
shared/                          auto (SVG animado), medidor (velocímetro)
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

### Regla de negocio: tres barreras
*Una misma placa no puede tener dos tickets ABIERTO al mismo tiempo* (409).
1. **Front**: validaciones de formato y rango. Guardar queda deshabilitado mientras haya errores.
2. **Back, Service**: `existsByPlacaAndEstado` al crear y `existsByPlacaAndEstadoAndIdNot` al editar → `ReglaNegocioException` → **409**.
3. **BD**: índice único parcial `ux_ticket_placa_abierto ON ticket(placa) WHERE estado='ABIERTO'`.
   Si dos peticiones llegan a la vez y ambas pasan el paso 2, PostgreSQL rechaza la segunda y el handler la traduce a **409**, no a 500.
   Se probó con 8 POST simultáneos: el resultado fue un 201 y siete 409.

### Base de datos (`bd.sql`)
- `tipo_vehiculo(id, nombre UNIQUE, tarifa_hora NUMERIC(10,2) CHECK > 0)`
- `ticket(id, codigo UNIQUE CHECK '^TK-[0-9]{4}$', placa CHECK '^[A-Z]{3}-[0-9]{4}$', fecha_ingreso TIMESTAMP, horas NUMERIC(5,2) CHECK 0..24, estado CHECK ABIERTO/CERRADO, tipo_vehiculo_id FK)`
- Las PK son `BIGINT GENERATED ALWAYS AS IDENTITY`. La semilla tiene 5 registros por tabla.
