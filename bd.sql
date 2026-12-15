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

-- ---------------------------------------------------------------------
-- Tabla relacionada: tipo_vehiculo
-- ---------------------------------------------------------------------
CREATE TABLE tipo_vehiculo (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    nombre      VARCHAR(50)   NOT NULL,
    tarifa_hora NUMERIC(10,2) NOT NULL,
    CONSTRAINT pk_tipo_vehiculo        PRIMARY KEY (id),
    CONSTRAINT uk_tipo_vehiculo_nombre UNIQUE (nombre),
    CONSTRAINT ck_tipo_vehiculo_tarifa CHECK (tarifa_hora > 0)
);

-- ---------------------------------------------------------------------
-- Tabla principal: ticket
-- ---------------------------------------------------------------------
CREATE TABLE ticket (
    id               BIGINT GENERATED ALWAYS AS IDENTITY,
    codigo           VARCHAR(7)   NOT NULL,
    placa            VARCHAR(8)   NOT NULL,
    fecha_ingreso    TIMESTAMP    NOT NULL,
    horas            NUMERIC(5,2) NOT NULL DEFAULT 0,
    estado           VARCHAR(10)  NOT NULL DEFAULT 'ABIERTO',
    tipo_vehiculo_id BIGINT       NOT NULL,
    CONSTRAINT pk_ticket               PRIMARY KEY (id),
    CONSTRAINT uk_ticket_codigo        UNIQUE (codigo),
    CONSTRAINT ck_ticket_codigo        CHECK (codigo ~ '^TK-[0-9]{4}$'),
    CONSTRAINT ck_ticket_placa         CHECK (placa ~ '^[A-Z]{3}-[0-9]{4}$'),
    CONSTRAINT ck_ticket_horas         CHECK (horas BETWEEN 0 AND 24),
    CONSTRAINT ck_ticket_estado        CHECK (estado IN ('ABIERTO', 'CERRADO')),
    CONSTRAINT fk_ticket_tipo_vehiculo FOREIGN KEY (tipo_vehiculo_id) REFERENCES tipo_vehiculo (id)
);

-- Última barrera de la regla de negocio: una placa solo puede tener UN ticket ABIERTO.
-- (índice único parcial: solo aplica a las filas con estado = 'ABIERTO')
CREATE UNIQUE INDEX ux_ticket_placa_abierto ON ticket (placa) WHERE estado = 'ABIERTO';

-- Acelera el JOIN con tipo_vehiculo
CREATE INDEX ix_ticket_tipo_vehiculo ON ticket (tipo_vehiculo_id);

-- ---------------------------------------------------------------------
-- Comentarios: DBeaver y pgAdmin los muestran como descripción de tablas y columnas
-- ---------------------------------------------------------------------
COMMENT ON TABLE  tipo_vehiculo             IS 'Catálogo de tipos de vehículo con su tarifa por hora';
COMMENT ON COLUMN tipo_vehiculo.nombre      IS 'Nombre único del tipo (Automóvil, Motocicleta...)';
COMMENT ON COLUMN tipo_vehiculo.tarifa_hora IS 'Tarifa en USD por hora, mayor que 0';

COMMENT ON TABLE  ticket                  IS 'Tickets de ingreso y salida de vehículos del parqueadero';
COMMENT ON COLUMN ticket.codigo           IS 'Código único con formato TK-0001';
COMMENT ON COLUMN ticket.placa            IS 'Placa con formato AAA-1234';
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
       t.placa,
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
INSERT INTO tipo_vehiculo (nombre, tarifa_hora) VALUES
    ('Automóvil',   1.50),
    ('Motocicleta', 0.75),
    ('Camioneta',   2.00),
    ('Bus',         3.50),
    ('Bicicleta',   0.25);

INSERT INTO ticket (codigo, placa, fecha_ingreso, horas, estado, tipo_vehiculo_id) VALUES
    ('TK-0001', 'PBA-1234', '2026-12-14 08:15:00', 2.50, 'CERRADO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Automóvil')),
    ('TK-0002', 'PCD-5678', '2026-12-14 09:00:00', 1.00, 'CERRADO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Motocicleta')),
    ('TK-0003', 'PBA-1234', '2026-12-15 07:45:00', 0.00, 'ABIERTO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Automóvil')),
    ('TK-0004', 'GYE-4321', '2026-12-15 08:30:00', 0.00, 'ABIERTO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Camioneta')),
    ('TK-0005', 'IBB-9087', '2026-12-15 10:10:00', 3.75, 'CERRADO',
        (SELECT id FROM tipo_vehiculo WHERE nombre = 'Bus'));

COMMIT;

-- Verificación rápida
SELECT codigo, placa, estado, horas, tipo_vehiculo, valor_pagar FROM v_ticket_detalle ORDER BY id;
