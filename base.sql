-- =====================================================================
-- PROYECTO BASE · Tabla de usuarios para el login (JWT)
-- Ejecutar una sola vez:  psql -h localhost -U postgres -d parqueadero -f base.sql
-- Los usuarios de prueba (admin / operador) los crea el backend al arrancar,
-- con la contraseña cifrada en BCrypt (clase UsuarioSeeder).
-- =====================================================================
DROP TABLE IF EXISTS usuario;

CREATE TABLE usuario (
    id            BIGINT GENERATED ALWAYS AS IDENTITY,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    rol           VARCHAR(20)  NOT NULL,
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT uk_usuario_username UNIQUE (username),
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('ADMIN', 'OPERADOR'))
);
