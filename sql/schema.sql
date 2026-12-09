CREATE TABLE rol (
    id_rol         SERIAL PRIMARY KEY,
    nombre         VARCHAR(30) NOT NULL UNIQUE,
    etiqueta       VARCHAR(60),
    descripcion    VARCHAR(200),
    sistema        BOOLEAN NOT NULL DEFAULT FALSE,
    activo         BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE usuario (
    id_usuario        SERIAL PRIMARY KEY,
    username          VARCHAR(50)  NOT NULL UNIQUE,
    password_hash     VARCHAR(255) NOT NULL,
    nombre_completo   VARCHAR(100),
    foto_perfil       VARCHAR(200),
    id_rol            INT NOT NULL REFERENCES rol(id_rol),
    intentos_fallidos INT NOT NULL DEFAULT 0,
    bloqueado         BOOLEAN NOT NULL DEFAULT FALSE,
    activo            BOOLEAN NOT NULL DEFAULT TRUE,
    ultimo_acceso     TIMESTAMP
);

CREATE TABLE cliente (
    id_cliente     SERIAL PRIMARY KEY,
    id_usuario     INT UNIQUE REFERENCES usuario(id_usuario),
    dni            CHAR(8)      NOT NULL UNIQUE,
    nombres        VARCHAR(80)  NOT NULL,
    apellidos      VARCHAR(80)  NOT NULL,
    email          VARCHAR(100) UNIQUE,
    telefono       VARCHAR(15),
    direccion      VARCHAR(150),
    fecha_registro TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE cuenta (
    id_cuenta      SERIAL PRIMARY KEY,
    id_cliente     INT NOT NULL REFERENCES cliente(id_cliente),
    numero_cuenta  VARCHAR(20) NOT NULL UNIQUE,
    tipo           VARCHAR(10) NOT NULL CHECK (tipo IN ('AHORRO','CORRIENTE')),
    saldo          NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (saldo >= 0),
    estado         VARCHAR(10) NOT NULL DEFAULT 'ACTIVA' CHECK (estado IN ('ACTIVA','BLOQUEADA','CERRADA')),
    fecha_apertura TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE movimiento (
    id_movimiento       SERIAL PRIMARY KEY,
    id_cuenta           INT NOT NULL REFERENCES cuenta(id_cuenta),
    tipo                VARCHAR(15) NOT NULL CHECK (tipo IN ('DEPOSITO','RETIRO','TRANSFERENCIA','PAGO_SERVICIO')),
    monto               NUMERIC(14,2) NOT NULL CHECK (monto > 0),
    descripcion         VARCHAR(200),
    saldo_posterior     NUMERIC(14,2),
    numero_comprobante  VARCHAR(20),
    id_usuario_registra INT REFERENCES usuario(id_usuario),
    fecha               TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE credito (
    id_credito       SERIAL PRIMARY KEY,
    id_cliente       INT NOT NULL REFERENCES cliente(id_cliente),
    id_asesor        INT REFERENCES usuario(id_usuario),
    monto            NUMERIC(14,2) NOT NULL CHECK (monto > 0),
    plazo_meses      INT NOT NULL CHECK (plazo_meses > 0),
    tasa_anual       NUMERIC(5,2) NOT NULL,
    estado           VARCHAR(15) NOT NULL DEFAULT 'SOLICITADO'
                     CHECK (estado IN ('SOLICITADO','EN_EVALUACION','APROBADO','RECHAZADO','DESEMBOLSADO')),
    observaciones    VARCHAR(300),
    fecha_solicitud  TIMESTAMP NOT NULL DEFAULT NOW(),
    fecha_evaluacion TIMESTAMP
);

CREATE TABLE notificacion (
    id_notificacion SERIAL PRIMARY KEY,
    id_cliente      INT NOT NULL REFERENCES cliente(id_cliente),
    mensaje         VARCHAR(400) NOT NULL,
    tipo            VARCHAR(20) NOT NULL DEFAULT 'CREDITO',
    leida           BOOLEAN NOT NULL DEFAULT FALSE,
    fecha           TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE bitacora (
    id_bitacora SERIAL PRIMARY KEY,
    id_usuario  INT REFERENCES usuario(id_usuario),
    accion      VARCHAR(100) NOT NULL,
    detalle     VARCHAR(300),
    nivel       VARCHAR(10) NOT NULL DEFAULT 'INFO' CHECK (nivel IN ('INFO','AVISO','ALERTA')),
    ip          VARCHAR(45),
    fecha       TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS permiso (
    id_permiso  SERIAL PRIMARY KEY,
    codigo      VARCHAR(40)  NOT NULL UNIQUE,
    nombre      VARCHAR(80)  NOT NULL,
    modulo      VARCHAR(20)  NOT NULL,
    descripcion VARCHAR(200),
    rutas       VARCHAR(400) NOT NULL,
    orden       INT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS rol_permiso (
    id_rol     INT NOT NULL REFERENCES rol(id_rol) ON DELETE CASCADE,
    id_permiso INT NOT NULL REFERENCES permiso(id_permiso) ON DELETE CASCADE,
    PRIMARY KEY (id_rol, id_permiso)
);

CREATE TABLE IF NOT EXISTS solicitud_apertura (
    id_solicitud     SERIAL PRIMARY KEY,
    codigo           VARCHAR(20) NOT NULL UNIQUE,
    id_cliente       INT NOT NULL REFERENCES cliente(id_cliente),
    tipo_cuenta      VARCHAR(10) NOT NULL CHECK (tipo_cuenta IN ('AHORRO','CORRIENTE')),
    estado           VARCHAR(12) NOT NULL DEFAULT 'PENDIENTE'
                     CHECK (estado IN ('PENDIENTE','APROBADA','RECHAZADA','ACTIVA')),
    motivo           VARCHAR(300),
    id_revisor       INT REFERENCES usuario(id_usuario),
    id_cuenta        INT REFERENCES cuenta(id_cuenta),
    fecha_solicitud  TIMESTAMP NOT NULL DEFAULT NOW(),
    fecha_revision   TIMESTAMP,
    fecha_activacion TIMESTAMP
);

CREATE INDEX idx_movimiento_cuenta ON movimiento(id_cuenta);
CREATE INDEX idx_movimiento_fecha ON movimiento(fecha);
CREATE INDEX idx_bitacora_fecha ON bitacora(fecha);
CREATE INDEX idx_credito_estado ON credito(estado);

INSERT INTO rol(nombre, sistema) VALUES ('ADMIN', TRUE),('CLIENTE', TRUE),('ASESOR', TRUE),('CAJERO', TRUE),('AUDITOR', TRUE);

ALTER TABLE solicitud_apertura ADD COLUMN IF NOT EXISTS reniec_nombres VARCHAR(160);
ALTER TABLE solicitud_apertura ADD COLUMN IF NOT EXISTS reniec_coincide BOOLEAN;
ALTER TABLE solicitud_apertura ADD COLUMN IF NOT EXISTS reniec_fecha TIMESTAMP;
ALTER TABLE solicitud_apertura ADD COLUMN IF NOT EXISTS reniec_id_usuario INT REFERENCES usuario(id_usuario);

CREATE TABLE IF NOT EXISTS consulta_reniec (
    dni              VARCHAR(8)  PRIMARY KEY,
    nombres          VARCHAR(100) NOT NULL,
    apellido_paterno VARCHAR(60)  NOT NULL,
    apellido_materno VARCHAR(60),
    fecha_consulta   TIMESTAMP NOT NULL DEFAULT NOW()
);

ALTER TABLE credito ADD COLUMN IF NOT EXISTS id_cuenta_desembolso INT REFERENCES cuenta(id_cuenta);
ALTER TABLE credito ADD COLUMN IF NOT EXISTS fecha_desembolso TIMESTAMP;

CREATE TABLE IF NOT EXISTS recibo (
    id_recibo         SERIAL PRIMARY KEY,
    servicio          VARCHAR(20)   NOT NULL,
    empresa           VARCHAR(60)   NOT NULL,
    codigo_suministro VARCHAR(12)   NOT NULL,
    titular           VARCHAR(100)  NOT NULL,
    periodo           VARCHAR(7)    NOT NULL,
    consumo           VARCHAR(40),
    monto             NUMERIC(12,2) NOT NULL CHECK (monto > 0),
    fecha_emision     DATE NOT NULL,
    fecha_vencimiento DATE NOT NULL,
    estado            VARCHAR(10)   NOT NULL DEFAULT 'PENDIENTE' CHECK (estado IN ('PENDIENTE','PAGADO')),
    id_movimiento     INT REFERENCES movimiento(id_movimiento),
    fecha_pago        TIMESTAMP,
    UNIQUE (servicio, codigo_suministro, periodo)
);

CREATE INDEX IF NOT EXISTS idx_recibo_suministro ON recibo(servicio, codigo_suministro);
