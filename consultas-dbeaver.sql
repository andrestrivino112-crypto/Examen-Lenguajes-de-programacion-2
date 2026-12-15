-- =====================================================================
-- Consultas útiles para revisar el módulo en DBeaver (o psql).
-- En DBeaver: Ctrl+Enter ejecuta la consulta donde está el cursor.
-- =====================================================================

-- 1) Resumen por tipo de vehículo (vista)
SELECT * FROM v_resumen_por_tipo;

-- 2) Totales por estado
SELECT estado, COUNT(*) AS tickets, SUM(horas) AS horas
FROM ticket GROUP BY estado ORDER BY estado;

-- 3) Tickets con el nombre del tipo y el valor a pagar (vista), los más recientes primero
SELECT * FROM v_ticket_detalle ORDER BY fecha_ingreso DESC LIMIT 100;

-- 4) Buscar por placa o código (cambie el texto)
SELECT * FROM v_ticket_detalle
WHERE placa ILIKE '%PBA%' OR codigo ILIKE '%PBA%'
ORDER BY fecha_ingreso DESC;

-- 5) Vehículos dentro del parqueadero ahora (tickets ABIERTO)
SELECT codigo, placa, tipo_vehiculo, fecha_ingreso
FROM v_ticket_detalle WHERE estado = 'ABIERTO' ORDER BY fecha_ingreso;

-- 6) Regla de negocio: ninguna placa puede tener 2 tickets ABIERTO (debe devolver 0 filas)
SELECT placa, COUNT(*) FROM ticket
WHERE estado = 'ABIERTO' AND placa IS NOT NULL GROUP BY placa HAVING COUNT(*) > 1;

-- 7) Últimos tickets registrados (aquí aparecen los de la carga masiva SOAP del sistema externo)
SELECT id, codigo, placa, estado, tipo_vehiculo, valor_pagar
FROM v_ticket_detalle ORDER BY id DESC LIMIT 100;

-- 8) Tickets por provincia (primera letra de la placa); las bicicletas no tienen placa
SELECT COALESCE(LEFT(placa, 1), '(sin placa)') AS letra, COUNT(*) AS tickets
FROM ticket GROUP BY 1 ORDER BY 2 DESC;

-- 9) Restricciones de la tabla ticket (PK, FK, UNIQUE, CHECK)
SELECT conname, pg_get_constraintdef(oid) AS definicion
FROM pg_constraint WHERE conrelid = 'ticket'::regclass ORDER BY conname;

-- 9b) Triggers de la tabla ticket (código automático y placa según el tipo)
SELECT tgname AS trigger, pg_get_triggerdef(oid) AS definicion
FROM pg_trigger WHERE tgrelid = 'ticket'::regclass AND NOT tgisinternal;

-- 9c) Tipos de vehículo y si llevan placa
SELECT id, nombre, tarifa_hora, requiere_placa FROM tipo_vehiculo ORDER BY id;

-- 9d) Próximo código que asignará la base de datos (no lo consume)
SELECT 'TK-' || lpad((last_value + CASE WHEN is_called THEN 1 ELSE 0 END)::text, 6, '0') AS proximo_codigo
FROM ticket_codigo_seq;

-- 10) Usuarios del login (la contraseña está cifrada con BCrypt)
SELECT id, username, rol, activo, LEFT(password_hash, 7) || '…' AS hash FROM usuario;
