-- =====================================================================
-- OPCIONAL · Datos de prueba masivos (300 tickets) para probar filtros y búsqueda.
-- No es parte de la semilla del examen (bd.sql deja exactamente 5 + 5).
-- Ejecutar DESPUÉS de bd.sql:
--   psql -h localhost -U postgres -d parqueadero -f datos-masivos.sql
-- Para volver a la semilla de 5 registros, ejecute de nuevo bd.sql.
-- Respeta todas las restricciones: el código lo genera la BD, placas únicas
-- (nunca hay dos tickets ABIERTO con la misma placa), las bicicletas van sin placa, horas 0..24.
-- =====================================================================
BEGIN;

SELECT setseed(0.42);   -- mismos datos "aleatorios" en cada ejecución

INSERT INTO ticket (placa, fecha_ingreso, horas, estado, tipo_vehiculo_id)
SELECT CASE WHEN tv.requiere_placa THEN
           -- primera letra = provincia de Ecuador; las otras dos y los 4 dígitos salen de g
           substr('PGAIHTLMCENOUXRSKVWYZBJQ', 1 + (g % 24), 1)
             || chr(65 + (g / 24) % 26)
             || chr(65 + (g * 7) % 26)
             || '-' || lpad(((g * 37) % 10000)::text, 4, '0')
       END,
       date_trunc('minute', LOCALTIMESTAMP - (random() * INTERVAL '30 days')),
       CASE WHEN estado = 'ABIERTO' THEN ROUND((random() * 6)::numeric, 2)
            ELSE ROUND((0.25 + random() * 23.75)::numeric, 2) END,
       estado,
       tv.id
FROM (
    SELECT g, CASE WHEN random() < 0.3 THEN 'ABIERTO' ELSE 'CERRADO' END AS estado
    FROM generate_series(0, 299) AS g
) datos
JOIN LATERAL (SELECT id, requiere_placa FROM tipo_vehiculo ORDER BY id OFFSET (g % 5) LIMIT 1) tv ON TRUE
ORDER BY g;

COMMIT;

SELECT estado, COUNT(*) FROM ticket GROUP BY estado ORDER BY estado;
