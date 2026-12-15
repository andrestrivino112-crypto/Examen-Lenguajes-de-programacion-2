-- =====================================================================
-- EXAMEN FINAL LP2 · Tema 1: Parqueadero - control de tickets
-- Crea desde cero las 2 tablas del módulo + semilla de 5 registros por tabla.
-- Ejecutar:  psql -h localhost -U postgres -d parqueadero -f bd.sql
-- =====================================================================
BEGIN;

DROP VIEW IF EXISTS v_resumen_por_tipo;
DROP VIEW IF EXISTS v_ticket_detalle;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS tipo_vehiculo;
DROP FUNCTION IF EXISTS fn_ticket_placa_segun_tipo();
DROP FUNCTION IF EXISTS fn_ticket_codigo();
DROP FUNCTION IF EXISTS siguiente_codigo_ticket();
DROP SEQUENCE IF EXISTS ticket_codigo_seq;

-- ---------------------------------------------------------------------
-- Tabla relacionada: tipo_vehiculo
-- ---------------------------------------------------------------------
CREATE TABLE tipo_vehiculo (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    nombre      VARCHAR(50)   NOT NULL,
    tarifa_hora NUMERIC(10,2) NOT NULL,
    requiere_placa BOOLEAN    NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_tipo_vehiculo        PRIMARY KEY (id),
    CONSTRAINT uk_tipo_vehiculo_nombre UNIQUE (nombre),
    CONSTRAINT ck_tipo_vehiculo_tarifa CHECK (tarifa_hora > 0)
);

-- ---------------------------------------------------------------------
-- Código automático del ticket: TK-000001, TK-000002...
-- Lo genera la base de datos (trigger tg_ticket_codigo): ni el front, ni REST, ni SOAP,
-- ni un INSERT manual pueden elegirlo, y después no se puede cambiar.
-- ---------------------------------------------------------------------
CREATE SEQUENCE ticket_codigo_seq START 1;

CREATE FUNCTION siguiente_codigo_ticket() RETURNS VARCHAR AS $$
    -- al menos 6 dígitos; si algún día pasa de 999999 crece sin cortar números
    SELECT 'TK-' || lpad(n::text, GREATEST(6, length(n::text)), '0')
    FROM (SELECT nextval('ticket_codigo_seq') AS n) s;
$$ LANGUAGE sql VOLATILE;

-- ---------------------------------------------------------------------
-- Tabla principal: ticket
-- ---------------------------------------------------------------------
CREATE TABLE ticket (
    id               BIGINT GENERATED ALWAYS AS IDENTITY,
    codigo           VARCHAR(20)  NOT NULL,             -- lo asigna tg_ticket_codigo
    placa            VARCHAR(8),                       -- NULL solo si el tipo no lleva placa (bicicleta)
    fecha_ingreso    TIMESTAMP    NOT NULL,
    horas            NUMERIC(5,2) NOT NULL DEFAULT 0,
    estado           VARCHAR(10)  NOT NULL DEFAULT 'ABIERTO',
    tipo_vehiculo_id BIGINT       NOT NULL,
    CONSTRAINT pk_ticket               PRIMARY KEY (id),
    CONSTRAINT uk_ticket_codigo        UNIQUE (codigo),
    CONSTRAINT ck_ticket_codigo        CHECK (codigo ~ '^TK-[0-9]{6,}$'),
    CONSTRAINT ck_ticket_placa         CHECK (placa IS NULL OR placa ~ '^[A-Z]{3}-[0-9]{4}$'),
    CONSTRAINT ck_ticket_horas         CHECK (horas BETWEEN 0 AND 24),
    CONSTRAINT ck_ticket_estado        CHECK (estado IN ('ABIERTO', 'CERRADO')),
    CONSTRAINT fk_ticket_tipo_vehiculo FOREIGN KEY (tipo_vehiculo_id) REFERENCES tipo_vehiculo (id)
);

-- Última barrera de la regla de negocio: una placa solo puede tener UN ticket ABIERTO.
-- (índice único parcial: solo aplica a las filas con estado = 'ABIERTO')
CREATE UNIQUE INDEX ux_ticket_placa_abierto ON ticket (placa) WHERE estado = 'ABIERTO';

-- Acelera el JOIN con tipo_vehiculo
CREATE INDEX ix_ticket_tipo_vehiculo ON ticket (tipo_vehiculo_id);

-- Código automático: se asigna al insertar y no se puede modificar
CREATE FUNCTION fn_ticket_codigo() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        NEW.codigo := siguiente_codigo_ticket();
    ELSIF NEW.codigo IS DISTINCT FROM OLD.codigo THEN
        RAISE EXCEPTION 'ck_ticket_codigo_inmutable: el código del ticket no se puede cambiar'
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_ticket_codigo
    BEFORE INSERT OR UPDATE OF codigo ON ticket
    FOR EACH ROW EXECUTE FUNCTION fn_ticket_codigo();

-- Última barrera de "placa según el tipo": los tipos que requieren placa la exigen
-- y los que no (bicicleta) no pueden tenerla. Un CHECK no puede leer otra tabla, por eso es un trigger.
CREATE FUNCTION fn_ticket_placa_segun_tipo() RETURNS trigger AS $$
DECLARE
    requiere BOOLEAN;
BEGIN
    SELECT requiere_placa INTO requiere FROM tipo_vehiculo WHERE id = NEW.tipo_vehiculo_id;
    IF requiere IS NULL THEN
        RETURN NEW;  -- el tipo no existe: lo rechaza la FK
    END IF;
    IF requiere AND NEW.placa IS NULL THEN
        RAISE EXCEPTION 'ck_ticket_placa_segun_tipo: este tipo de vehículo requiere placa'
            USING ERRCODE = 'check_violation';
    END IF;
    IF NOT requiere AND NEW.placa IS NOT NULL THEN
        RAISE EXCEPTION 'ck_ticket_placa_segun_tipo: este tipo de vehículo no lleva placa'
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_ticket_placa_segun_tipo
    BEFORE INSERT OR UPDATE OF placa, tipo_vehiculo_id ON ticket
    FOR EACH ROW EXECUTE FUNCTION fn_ticket_placa_segun_tipo();

-- ---------------------------------------------------------------------
-- Comentarios: DBeaver y pgAdmin los muestran como descripción de tablas y columnas
-- ---------------------------------------------------------------------
COMMENT ON TABLE  tipo_vehiculo             IS 'Catálogo de tipos de vehículo con su tarifa por hora';
COMMENT ON COLUMN tipo_vehiculo.nombre      IS 'Nombre único del tipo (Automóvil, Motocicleta...)';
COMMENT ON COLUMN tipo_vehiculo.tarifa_hora IS 'Tarifa en USD por hora, mayor que 0';
COMMENT ON COLUMN tipo_vehiculo.requiere_placa IS 'FALSE para vehículos sin placa (bicicleta)';

COMMENT ON TABLE  ticket                  IS 'Tickets de ingreso y salida de vehículos del parqueadero';
COMMENT ON COLUMN ticket.codigo           IS 'Código único automático (TK-000001), sirve para buscar el ticket';
COMMENT ON COLUMN ticket.placa            IS 'Placa AAA-1234; NULL si el tipo de vehículo no lleva placa';
COMMENT ON COLUMN ticket.fecha_ingreso    IS 'Fecha y hora de ingreso del vehículo';
COMMENT ON COLUMN ticket.horas            IS 'Horas de permanencia, entre 0 y 24';
COMMENT ON COLUMN ticket.estado           IS 'ABIERTO (vehículo dentro) o CERRADO (ya salió)';
COMMENT ON COLUMN ticket.tipo_vehiculo_id IS 'FK a tipo_vehiculo';

-- ---------------------------------------------------------------------
-- Vistas de consulta (para revisar los datos en DBeaver; la aplicación no las usa)
-- ---------------------------------------------------------------------
CREATE VIEW v_ticket_detalle AS
SELECT t.id,
       t.codigo,
       COALESCE(t.placa, '(sin placa)')       AS placa,
       t.fecha_ingreso,
       t.horas,
       t.estado,
       tv.nombre                              AS tipo_vehiculo,
       tv.tarifa_hora,
       ROUND(t.horas * tv.tarifa_hora, 2)     AS valor_pagar
FROM ticket t
JOIN tipo_vehiculo tv ON tv.id = t.tipo_vehiculo_id;
COMMENT ON VIEW v_ticket_detalle IS 'Ticket con el nombre del tipo de vehículo y el valor a pagar';

CREATE VIEW v_resumen_por_tipo AS
SELECT tv.nombre                                              AS tipo_vehiculo,
       COUNT(t.id)                                            AS total_tickets,
       COUNT(t.id) FILTER (WHERE t.estado = 'ABIERTO')        AS abiertos,
       COUNT(t.id) FILTER (WHERE t.estado = 'CERRADO')        AS cerrados,
       COALESCE(SUM(ROUND(t.horas * tv.tarifa_hora, 2)), 0)   AS valor_total
FROM tipo_vehiculo tv
LEFT JOIN ticket t ON t.tipo_vehiculo_id = tv.id
GROUP BY tv.id, tv.nombre
ORDER BY tv.nombre;
COMMENT ON VIEW v_resumen_por_tipo IS 'Cantidad de tickets y valor total por tipo de vehículo';

-- ---------------------------------------------------------------------
-- Semilla: 5 registros por tabla
-- ---------------------------------------------------------------------
INSERT INTO tipo_vehiculo (nombre, tarifa_hora, requiere_placa) VALUES
    ('Automóvil',   1.50, TRUE),
    ('Motocicleta', 0.75, TRUE),
    ('Camioneta',   2.00, TRUE),
    ('Bus',         3.50, TRUE),
    ('Bicicleta',   0.25, FALSE);

-- El código no se escribe: lo pone la base de datos (TK-000001 ... TK-000005)
INSERT INTO ticket (placa, fecha_ingreso, horas, estado, tipo_vehiculo_id) VALUES
    ('PBA-1234', '2026-12-14 08:15:00', 2.50, 'CERRADO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Automóvil')),
    (NULL,       '2026-12-14 09:00:00', 1.00, 'CERRADO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Bicicleta')),
    ('PBA-1234', '2026-12-15 07:45:00', 0.00, 'ABIERTO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Automóvil')),
    ('GYE-4321', '2026-12-15 08:30:00', 0.00, 'ABIERTO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Camioneta')),
    ('IBB-9087', '2026-12-15 10:10:00', 3.75, 'CERRADO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Bus'));

COMMIT;

-- Verificación rápida
SELECT codigo, placa, estado, horas, tipo_vehiculo, valor_pagar FROM v_ticket_detalle ORDER BY id;
