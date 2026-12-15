-- =====================================================================
-- OPCIONAL · Datos de prueba masivos (300 tickets) para probar filtros y búsqueda.
-- No es parte de la semilla del examen (bd.sql deja exactamente 5 + 5).
-- Ejecutar DESPUÉS de bd.sql:
--   psql -h localhost -U postgres -d parqueadero -f datos-masivos.sql
-- Para volver a la semilla de 5 registros, ejecute de nuevo bd.sql.
-- Respeta todas las restricciones: códigos TK-1000..TK-1299, placas únicas
-- (por eso nunca hay dos tickets ABIERTO con la misma placa), horas 0..24.
-- =====================================================================
BEGIN;

SELECT setseed(0.42);   -- mismos datos "aleatorios" en cada ejecución

INSERT INTO ticket (codigo, placa, fecha_ingreso, horas, estado, tipo_vehiculo_id)
SELECT 'TK-' || (1000 + g)::text,
       -- primera letra = provincia de Ecuador; las otras dos y los 4 dígitos salen de g
       substr('PGAIHTLMCENOUXRSKVWYZBJQ', 1 + (g % 24), 1)
         || chr(65 + (g / 24) % 26)
         || chr(65 + (g * 7) % 26)
         || '-' || lpad(((g * 37) % 10000)::text, 4, '0'),
       date_trunc('minute', LOCALTIMESTAMP - (random() * INTERVAL '30 days')),
       CASE WHEN estado = 'ABIERTO' THEN ROUND((random() * 6)::numeric, 2)
            ELSE ROUND((0.25 + random() * 23.75)::numeric, 2) END,
       estado,
       (SELECT id FROM tipo_vehiculo ORDER BY id OFFSET (g % 5) LIMIT 1)
FROM (
    SELECT g, CASE WHEN random() < 0.3 THEN 'ABIERTO' ELSE 'CERRADO' END AS estado
    FROM generate_series(0, 299) AS g
) datos;

COMMIT;

SELECT estado, COUNT(*) FROM ticket GROUP BY estado ORDER BY estado;
