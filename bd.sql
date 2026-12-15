-- =====================================================================
-- EXAMEN FINAL LP2 · Tema 1: Parqueadero - control de tickets
-- Crea desde cero las 2 tablas del módulo + semilla de 5 registros por tabla.
-- Ejecutar:  psql -h localhost -U postgres -d parqueadero -f bd.sql
-- =====================================================================
BEGIN;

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
SELECT t.codigo, t.placa, t.estado, t.horas, tv.nombre AS tipo, tv.tarifa_hora
FROM ticket t JOIN tipo_vehiculo tv ON tv.id = t.tipo_vehiculo_id
ORDER BY t.id;
