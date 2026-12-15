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
SELECT placa, COUNT(*) FROM ticket WHERE estado = 'ABIERTO' GROUP BY placa HAVING COUNT(*) > 1;

-- 7) Tickets que llegaron por la carga masiva SOAP del sistema externo
--    (el generador usa códigos desde TK-2000; el CSV de ejemplo, TK-5001 a TK-5008)
SELECT codigo, placa, estado, tipo_vehiculo, valor_pagar
FROM v_ticket_detalle WHERE codigo >= 'TK-2000' ORDER BY codigo;

-- 8) Tickets por provincia (primera letra de la placa)
SELECT LEFT(placa, 1) AS letra, COUNT(*) AS tickets
FROM ticket GROUP BY 1 ORDER BY 2 DESC;

-- 9) Restricciones de la tabla ticket (PK, FK, UNIQUE, CHECK)
SELECT conname, pg_get_constraintdef(oid) AS definicion
FROM pg_constraint WHERE conrelid = 'ticket'::regclass ORDER BY conname;

-- 10) Usuarios del login (la contraseña está cifrada con BCrypt)
SELECT id, username, rol, activo, LEFT(password_hash, 7) || '…' AS hash FROM usuario;
