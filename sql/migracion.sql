ALTER TABLE usuario ADD COLUMN IF NOT EXISTS nombre_completo VARCHAR(100);
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS foto_perfil VARCHAR(200);
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS ultimo_acceso TIMESTAMP;

ALTER TABLE cliente ADD COLUMN IF NOT EXISTS direccion VARCHAR(150);
ALTER TABLE cliente ADD COLUMN IF NOT EXISTS fecha_registro TIMESTAMP NOT NULL DEFAULT NOW();

ALTER TABLE movimiento ADD COLUMN IF NOT EXISTS saldo_posterior NUMERIC(14,2);
ALTER TABLE movimiento ADD COLUMN IF NOT EXISTS numero_comprobante VARCHAR(20);
ALTER TABLE movimiento ADD COLUMN IF NOT EXISTS id_usuario_registra INT REFERENCES usuario(id_usuario);

ALTER TABLE credito ADD COLUMN IF NOT EXISTS fecha_evaluacion TIMESTAMP;

ALTER TABLE bitacora ADD COLUMN IF NOT EXISTS nivel VARCHAR(10) NOT NULL DEFAULT 'INFO';
ALTER TABLE bitacora ADD COLUMN IF NOT EXISTS ip VARCHAR(45);

CREATE TABLE IF NOT EXISTS notificacion (
    id_notificacion SERIAL PRIMARY KEY,
    id_cliente      INT NOT NULL REFERENCES cliente(id_cliente),
    mensaje         VARCHAR(400) NOT NULL,
    tipo            VARCHAR(20) NOT NULL DEFAULT 'CREDITO',
    leida           BOOLEAN NOT NULL DEFAULT FALSE,
    fecha           TIMESTAMP NOT NULL DEFAULT NOW()
);
ALTER TABLE notificacion ADD COLUMN IF NOT EXISTS tipo VARCHAR(20) NOT NULL DEFAULT 'CREDITO';

CREATE INDEX IF NOT EXISTS idx_movimiento_cuenta ON movimiento(id_cuenta);
CREATE INDEX IF NOT EXISTS idx_movimiento_fecha ON movimiento(fecha);
CREATE INDEX IF NOT EXISTS idx_bitacora_fecha ON bitacora(fecha);
CREATE INDEX IF NOT EXISTS idx_credito_estado ON credito(estado);

ALTER TABLE rol ADD COLUMN IF NOT EXISTS etiqueta VARCHAR(60);
ALTER TABLE rol ADD COLUMN IF NOT EXISTS descripcion VARCHAR(200);
ALTER TABLE rol ADD COLUMN IF NOT EXISTS sistema BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE rol ADD COLUMN IF NOT EXISTS activo BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE rol ADD COLUMN IF NOT EXISTS fecha_creacion TIMESTAMP NOT NULL DEFAULT NOW();

INSERT INTO rol (nombre)
SELECT v.nombre FROM (VALUES ('ADMIN'), ('CLIENTE'), ('ASESOR'), ('CAJERO'), ('AUDITOR')) AS v(nombre)
WHERE NOT EXISTS (SELECT 1 FROM rol r WHERE r.nombre = v.nombre);

UPDATE rol SET sistema = TRUE WHERE nombre IN ('ADMIN', 'CLIENTE', 'ASESOR', 'CAJERO', 'AUDITOR');
UPDATE rol SET etiqueta = 'Administrador', descripcion = 'Gestiona roles, permisos, usuarios, clientes, cuentas y solicitudes del banco.' WHERE nombre = 'ADMIN' AND etiqueta IS NULL;
UPDATE rol SET etiqueta = 'Cliente', descripcion = 'Usa la banca en línea para consultar, transferir, pagar y solicitar créditos.' WHERE nombre = 'CLIENTE' AND etiqueta IS NULL;
UPDATE rol SET etiqueta = 'Asesor de crédito', descripcion = 'Evalúa y resuelve las solicitudes de crédito de los clientes.' WHERE nombre = 'ASESOR' AND etiqueta IS NULL;
UPDATE rol SET etiqueta = 'Cajero', descripcion = 'Atiende en ventanilla, registra depósitos y retiros y aprueba aperturas de cuenta.' WHERE nombre = 'CAJERO' AND etiqueta IS NULL;
UPDATE rol SET etiqueta = 'Auditor', descripcion = 'Supervisa la bitácora, las transacciones y los riesgos sin modificar datos.' WHERE nombre = 'AUDITOR' AND etiqueta IS NULL;
UPDATE rol SET etiqueta = INITCAP(LOWER(nombre)) WHERE etiqueta IS NULL;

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

INSERT INTO permiso (codigo, nombre, modulo, descripcion, rutas, orden) VALUES
('CLIENTE_RESUMEN', 'Resumen y notificaciones', 'CLIENTE', 'Ver saldos, cuentas, novedades y notificaciones.', '/cliente/dashboard,/cliente/notificaciones', 10),
('CLIENTE_MOVIMIENTOS', 'Movimientos y estado de cuenta', 'CLIENTE', 'Consultar el historial y descargar el estado de cuenta.', '/cliente/movimientos,/reportes/cliente', 11),
('CLIENTE_TRANSFERENCIAS', 'Transferencias', 'CLIENTE', 'Transferir dinero entre cuentas.', '/cliente/transferencia', 12),
('CLIENTE_PAGOS', 'Pago de servicios', 'CLIENTE', 'Pagar luz, agua, telefonía e internet.', '/cliente/pagos', 13),
('CLIENTE_CREDITOS', 'Créditos', 'CLIENTE', 'Solicitar créditos y ver su cronograma.', '/cliente/credito', 14),
('ASESOR_PANEL', 'Panel del asesor', 'ASESOR', 'Indicadores de la cartera de créditos.', '/asesor/panel', 20),
('ASESOR_SOLICITUDES', 'Evaluar créditos', 'ASESOR', 'Revisar, evaluar, aprobar o rechazar solicitudes de crédito.', '/asesor/solicitudes,/asesor/solicitud,/asesor/cliente,/reportes/asesor/creditos', 21),
('ASESOR_RESUELTAS', 'Créditos resueltos', 'ASESOR', 'Consultar créditos resueltos y sus cronogramas.', '/asesor/resueltas,/asesor/credito,/reportes/asesor/cronograma', 22),
('CAJA_PANEL', 'Panel de caja', 'CAJERO', 'Resumen de la jornada y comprobantes.', '/cajero/panel,/cajero/comprobante,/reportes/cajero/operaciones', 30),
('CAJA_DEPOSITOS', 'Depósitos', 'CAJERO', 'Registrar depósitos en ventanilla.', '/cajero/deposito', 31),
('CAJA_RETIROS', 'Retiros', 'CAJERO', 'Registrar retiros en ventanilla.', '/cajero/retiro', 32),
('CAJA_CUENTAS', 'Consultar cuentas', 'CAJERO', 'Ver cuentas, movimientos y bloquear o activar cuentas.', '/cajero/cuentas', 33),
('CAJA_CLIENTES', 'Clientes en ventanilla', 'CAJERO', 'Registrar clientes presenciales y abrir cuentas.', '/cajero/clientes,/reportes/cajero/clientes', 34),
('CAJA_SOLICITUDES', 'Solicitudes de apertura', 'CAJERO', 'Revisar, aprobar o rechazar registros web y activar sus cuentas.', '/cajero/solicitudes', 35),
('AUDITORIA_PANEL', 'Panel de auditoría', 'AUDITOR', 'Indicadores de control del banco.', '/auditor/panel', 40),
('AUDITORIA_BITACORA', 'Bitácora', 'AUDITOR', 'Revisar las acciones registradas de todos los usuarios.', '/auditor/bitacora,/reportes/auditor/bitacora', 41),
('AUDITORIA_TRANSACCIONES', 'Transacciones', 'AUDITOR', 'Revisar todas las transacciones del banco.', '/auditor/transacciones,/reportes/auditor/transacciones', 42),
('AUDITORIA_RIESGOS', 'Riesgos', 'AUDITOR', 'Detectar operaciones inusuales con reglas de control.', '/auditor/riesgos,/reportes/auditor/riesgos', 43),
('ADMIN_PANEL', 'Panel de administración', 'ADMIN', 'Estadísticas generales de la gestión del banco.', '/admin/panel', 50),
('ADMIN_ROLES', 'Roles y permisos', 'ADMIN', 'Crear, editar y eliminar roles y asignar sus permisos.', '/admin/roles', 51),
('ADMIN_USUARIOS', 'Usuarios y trabajadores', 'ADMIN', 'Registrar, editar, bloquear y desactivar usuarios.', '/admin/usuarios,/reportes/admin/usuarios', 52),
('ADMIN_CLIENTES', 'Clientes y cuentas', 'ADMIN', 'Ver clientes y cuentas bancarias y cambiar el estado de las cuentas.', '/admin/clientes,/admin/cuentas,/reportes/admin/clientes,/reportes/admin/cuentas', 53),
('ADMIN_SOLICITUDES', 'Supervisar solicitudes', 'ADMIN', 'Supervisar y gestionar las solicitudes de apertura.', '/admin/solicitudes,/reportes/admin/solicitudes', 54),
('ADMIN_REPORTES', 'Estadísticas y reportes', 'ADMIN', 'Consultar estadísticas y generar reportes de gestión.', '/admin/reportes,/reportes/admin', 55)
ON CONFLICT (codigo) DO UPDATE SET nombre = EXCLUDED.nombre, modulo = EXCLUDED.modulo,
    descripcion = EXCLUDED.descripcion, rutas = EXCLUDED.rutas, orden = EXCLUDED.orden;

INSERT INTO rol_permiso (id_rol, id_permiso)
SELECT r.id_rol, p.id_permiso FROM rol r JOIN permiso p ON p.modulo = r.nombre
WHERE r.nombre IN ('ADMIN', 'CLIENTE', 'ASESOR', 'CAJERO', 'AUDITOR')
  AND NOT EXISTS (SELECT 1 FROM rol_permiso rp WHERE rp.id_rol = r.id_rol)
ON CONFLICT DO NOTHING;

INSERT INTO rol_permiso (id_rol, id_permiso)
SELECT r.id_rol, p.id_permiso FROM rol r JOIN permiso p ON p.codigo IN ('ADMIN_ROLES', 'ADMIN_USUARIOS')
WHERE r.nombre = 'ADMIN'
ON CONFLICT DO NOTHING;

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

CREATE INDEX IF NOT EXISTS idx_solicitud_estado ON solicitud_apertura(estado);
CREATE INDEX IF NOT EXISTS idx_solicitud_cliente ON solicitud_apertura(id_cliente);
CREATE INDEX IF NOT EXISTS idx_usuario_rol ON usuario(id_rol);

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
