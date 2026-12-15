# Declaración de uso de inteligencia artificial

> Los apartados marcados con **[COMPLETAR]** los debe escribir el estudiante con sus propias palabras.
> Según la sección 5 del examen, si lo declarado aquí no coincide con lo que se explica en la defensa,
> se califica como falta de transparencia.

## 1. Herramientas usadas y versión
| Herramienta | Versión | Dónde |
|---|---|---|
| Claude Code (Anthropic), modelo Claude Opus 5.5 (`claude-opus-5-5`) | extensión de VS Code, diciembre de 2026 | Generación del proyecto completo |
| **[COMPLETAR]** otras herramientas, si las hubo | | |

## 2. Para qué se usó
- Generar el backend Spring Boot en 3 capas: entidades, repositorios, DTOs, servicio con la regla de negocio, controladores REST, manejo de errores, seguridad JWT y servicio SOAP JAX-WS.
- Generar `bd.sql` (tablas, restricciones y semilla) y `base.sql`.
- Generar el frontend Angular: login, interceptor JWT, listado y formulario reactivo.
- Generar la colección de Postman/Insomnia, el proyecto de SoapUI y este README.
- Generar la operación SOAP de carga masiva y el sistema externo (`sistema-externo/`) que la usa.
- Hacer que el código del ticket sea automático, que la bicicleta no pida placa, endurecer la seguridad, cambiar el logo, la tipografía y agregar el modo claro.
- Probar todo (curl, newman, navegador) y corregir los errores que aparecieron.

## 3. Prompts principales (tal como se escribieron)
```
quiero que en esta carpeta hagas el proyecto del tema de estudiante uno el de los parqueaderos con los
requirimientos de del documento quiero que este estructurado en 3 capas y con arquitectura solid con java
y angular y jwt con todo lo que te pide el documento
```
(Se adjuntó el PDF del examen, convertido a texto.)

```
haz git init y el commit base-examen y quiero que se pueda visualizar en la base de datos en el dbeaver y mejora
el frontend quier oque no uses esquinas redondeadas usa estetica marcada como si fuera un programa de nerv de neon
genesis evangelion que que use los colores  calidos que use verde morado y azul que el tipo de letra sea el de
evangelion y que sea mas sencillo de usar no en lista quiero que ordenes por etiquetas agrega un filro para poder
buscar mejor entrecientos de carros y quiero haya filtros por todo asi seria mas facil de encontrar y agrega
animaciones dinamicas con tematica de carros
```

```
si haz los commitsy deja todo listo para ver en dbeaver y deja un sistema externo para poder mandar datos masivos por
soap a este sistema
```

```
quier que todo esta validado que no se pueda redirigir que este protegido todo eso y que hay un error es que pide
placa para las bicicletas y las bicivletas no tienen placa  siento que lo del codigo deberia ser automatico y se use
para buscar pq para que yo quiero poner un codigo a cada vehiculo debe de dar automatico el codigo mejora el logo y has
que las letras sen mas legibles pon un modo claro
```

**[COMPLETAR]** con los demás prompts que uses, por ejemplo para pedir cambios o explicaciones.

## 4. Partes asistidas por IA
Todo el código inicial del repositorio lo generó la IA, incluido el rediseño del frontend (tablero por etiquetas, filtros y animaciones), las vistas y comentarios de `bd.sql`, `datos-masivos.sql` y la conexión de DBeaver: `backend/`, `frontend/src/app/`, `bd.sql`, `base.sql`, `colecciones/`, `consultas-dbeaver.sql`, `sistema-externo/` y `README.md`.
También: el código automático (secuencia y trigger en `bd.sql`), la regla de placa según el tipo de vehículo, el límite de intentos de login, las cabeceras de seguridad, los guards del front, el logo, las fuentes IBM Plex y el modo claro.
El esqueleto del frontend lo creó el comando oficial `ng new` de Angular CLI 22.

## 5. Qué modifiqué del código generado (ejemplo concreto)
**[COMPLETAR]**: describe un cambio real que hiciste tú. Por ejemplo: un mensaje de validación, un campo o el orden del listado. Indica el archivo y la línea.

## 6. Cómo verifiqué que la solución es correcta
Pruebas hechas durante la generación (repítelas tú antes de la defensa):
- **psql**: `bd.sql` se ejecutó dos veces seguidas sobre una base vacía, sin errores. Se revisó que la semilla tenga 5 + 5 filas.
- **REST** (colección Postman ejecutada con newman, 22 peticiones):
  201 + Location, 200, 204; 400 (Bean Validation, enum inválido, id no numérico); 404; 409 (placa con ticket ABIERTO al crear y al editar, código duplicado); 401 sin token y con token falso; 403 al eliminar como OPERADOR.
- **Barrera de la BD**: 8 POST simultáneos con la misma placa ABIERTO dieron un 201 y siete 409. El log muestra que varios de esos 409 vienen del índice `ux_ticket_placa_abierto`, traducido por `GlobalExceptionHandler` (no 500).
- **SOAP**: `?wsdl` responde 200. `TK-0001` devuelve los datos reales. `TK-9999` devuelve un `SOAP Fault` con `TicketNoEncontradoFault`.
- **Front** (navegador): login con cada rol; errores por campo y Guardar deshabilitado; el 409 del back se muestra; crear, editar y eliminar; el 403 se muestra al OPERADOR.
- **Pruebas unitarias**: `mvn test`, 9 pruebas: reglas de negocio en `TicketServiceImplTest` (placa ABIERTO, placa según el tipo, código) y el bloqueo de intentos en `LimiteIntentosTest`.
- **Código automático y bicicletas** (psql y curl): un `INSERT` manual con `codigo = 'TK-999999'` recibe igual el siguiente código; un `UPDATE` del código lo rechaza el trigger; una bicicleta con placa o un automóvil sin placa los rechaza el trigger en la BD y el Service con 400 en el campo `placa`; enviar `codigo` en el JSON responde 400.
- **Seguridad** (curl y navegador): 6 logins fallidos seguidos → 401 ×5 y luego 429 con `Retry-After`; un JWT con el rol cambiado a mano → 401; `Location` es relativa aunque se mande otra cabecera `Host`; las respuestas traen `Content-Security-Policy`, `X-Frame-Options: DENY` y `Referrer-Policy`; un SOAP con entidad externa (XXE) no lee el archivo; en el front, `/tickets/abc/editar` vuelve al tablero y un token basura en el navegador manda al login.
- **Carga masiva SOAP**: el sistema externo envió el CSV de ejemplo (8 registrados, 8 rechazados con su motivo) y 400 tickets generados con 7 % de errores; la colección completa (32 peticiones) pasó en newman con los códigos esperados.

**[COMPLETAR]**: tus propias pruebas en Insomnia y SoapUI.

## 7. Error o limitación de la IA que se detectó y cómo se corrigió
**El SOAP Fault no funcionaba en el JAR ejecutable.** La primera versión de `SoapConfig` publicaba el endpoint con
`Endpoint.publish(url, impl)`. La consulta con un código existente respondía bien, pero con un código inexistente el servidor
devolvía HTTP 500 **con el cuerpo vacío** en lugar del SOAP Fault. El log mostraba:
```
jakarta.xml.bind.JAXBException: Implementation of Jakarta XML Binding-API has not been found on module path or classpath.
```
Causa: los hilos del servidor HTTP de JAX-WS usan el classloader del sistema. Dentro del JAR de Spring Boot, ese classloader
no ve `jaxb-runtime`, y el contexto JAXB del Fault se crea recién en ese hilo, cuando ocurre el primer error.
Corrección: crear el endpoint con `Endpoint.create(...)` y asignarle un `Executor` cuyos hilos usan el classloader de
la aplicación (`SoapConfig.hilosConClassLoaderDeSpring()`). Después de eso, SoapUI y curl reciben el `<S:Fault>` correcto.

**Tipografía:** se pidió "la letra de Evangelion". Esa fuente (Matisse EB, de Fontworks) es comercial y la IA no puede
incluirla. Se usó Shippori Mincho B1 ExtraBold, una fuente libre parecida, y el CSS deja Matisse EB como primera opción
por si está instalada.

**Pruebas en el navegador del rediseño:**
- Las tarjetas no se veían en la primera captura. No era un error: la captura se tomó durante la animación de entrada.
- Los autos de la carretera aparecían amontonados a la izquierda antes de que empezara su animación. Se corrigió con `animation-fill-mode: both`.
- Los campos de fecha se salían del panel de filtros. Se pusieron uno debajo del otro.
- Había 1px de desplazamiento horizontal en el móvil. Se corrigió con `overflow-x: clip`.

Otra limitación: la IA generó la configuración para Java 21, pero el JDK por defecto de la máquina era el 27, que Spring Boot 3.5
no soporta oficialmente. Se agregó `.mise.toml` y una nota en el README.

**Errores de la IA en los últimos cambios (detectados al probar):**
- `LimiteIntentos` tenía dos constructores (uno para las pruebas con reloj fijo) y Spring no arrancaba: "No default constructor found". Se marcó el constructor público con `@Autowired`.
- El guard que valida el id de `/tickets/:id/editar` leía el segmento equivocado de la URL (`segmentos[1]` en lugar de `segmentos[0]`). En el navegador, la búsqueda por código encontraba el ticket pero volvía al tablero. Se corrigió y se volvió a probar.
- Al cambiar el tipo de vehículo, el formulario leía el tipo desde una señal que todavía no se había actualizado. Se cambió para leer el valor del control directamente.
- En el móvil, el título del login se cortaba al lado del logo nuevo. Se puso el logo arriba en pantallas angostas.

**[COMPLETAR]** con cualquier otro error que encuentres tú.

## 8. Qué decidí y escribí sin IA
**[COMPLETAR]**: por ejemplo, las decisiones que puedes justificar en la defensa (por qué la regla está en el Service, por qué 409 y no 400, por qué un índice único parcial) y el cambio en vivo.
