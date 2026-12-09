# FacilBank

Sistema web de banca digital con cuatro perfiles de usuario: Cliente, Asesor de Crédito, Cajero y Auditor.

## Tecnologías

Java 17 · Maven · Spring Boot 3.3.4 (solo capa web) · Thymeleaf · JDBC puro con PostgreSQL ·
BCrypt para contraseñas · Apache POI para los reportes en Excel · HTML, CSS y JavaScript propios.

## Puesta en marcha

1. Abrir la carpeta en IntelliJ IDEA (`File > Open`) y esperar a que Maven descargue las dependencias.
2. Base de datos:
   - Instalación nueva: crear la base `facilbank` y ejecutar `sql/schema.sql`.
   - Base de una versión anterior: ejecutar `sql/migracion.sql` (solo agrega lo que falta).
3. Copiar `src/main/resources/db.properties.example` como `db.properties` (misma carpeta) y poner el usuario y la clave de PostgreSQL.
   Para la verificación con RENIEC, copiar `decolecta.properties.example` como `decolecta.properties` en la raíz y poner el token de Decolecta (opcional).
4. Ejecutar `facilbank.app.FacilBankApplication` y abrir http://localhost:8080

Las fotos de perfil se guardan en la carpeta `fotos-perfil` del proyecto (configurable con
`facilbank.fotos.dir` en `application.properties`).

### Usuarios de prueba

Se crean solos en el primer arranque. Todos usan la contraseña `1234`.

| Usuario | Perfil |
|---|---|
| cliente1, cliente2, cliente3 | Cliente |
| asesor1 | Asesor de crédito |
| cajero1 | Cajero |
| auditor1 | Auditor |

Si un usuario se bloquea por tres intentos fallidos:
`UPDATE usuario SET bloqueado = false, intentos_fallidos = 0 WHERE username = 'cliente1';`

## Funcionalidades por perfil

**Cliente:** iniciar y cerrar sesión · resumen con saldo total, gráficos y últimos movimientos ·
movimientos con filtros, paginación y descarga en Excel · transferencias entre cuentas ·
pago de servicios · solicitud de crédito con simulador y cronograma · notificaciones.

**Asesor de crédito:** panel con indicadores de cartera y gráfico por estado ·
solicitudes pendientes y resueltas con filtros y paginación · historial financiero del cliente ·
registro de observaciones · aprobación o rechazo · cronograma de pagos y su descarga en Excel.

**Cajero:** panel de caja con el arqueo del día · registro de clientes con apertura de cuenta y
usuario de banca en línea · depósitos y retiros con comprobante imprimible · consulta de cuentas,
bloqueo y reactivación · listado de clientes con búsqueda, paginación y descarga en Excel.

**Auditor:** panel con fondos administrados, actividad del día y gráficos · bitácora filtrable ·
revisión de todas las transacciones · reporte de riesgos según reglas de control ·
descarga en Excel de bitácora, transacciones y riesgos.

**Todos:** perfil con foto, cambio de nombre y cambio de contraseña.

## Arquitectura

| Capa | Paquetes |
|---|---|
| Presentación | `controller` y plantillas Thymeleaf en `resources/templates` |
| Lógica de negocio | `service`, `model` y `patterns` |
| Acceso a datos | `dao`, `dao.impl`, `dao.factory` y `util.ConexionBD` |
| Datos | PostgreSQL |

## Patrones aplicados

| Categoría | Patrón | Dónde |
|---|---|---|
| Creacional | Singleton | `util.ConexionBD` |
| Creacional | Factory | `dao.factory.DAOFactory` |
| Estructural | Facade | `patterns.facade.EvaluacionCreditoFacade`, `patterns.facade.OperacionCajaFacade` |
| Comportamiento | State | `patterns.state.EstadoCredito` y sus cuatro estados |
| Comportamiento | Observer | `patterns.observer.CreditoSubject` con los observadores de notificación y bitácora |
| Comportamiento | Strategy | `patterns.strategy.ReglaRiesgo` (reglas de auditoría) y `ExportadorReporte` (Excel o CSV) |
| GRASP | Controlador | clases del paquete `controller` |
| GRASP | Experto | `Cuenta`, `Credito` y `Movimiento` |
| Arquitectural | MVC y DAO (Repository) | controladores, modelo y vistas; interfaces DAO sobre JDBC |

## Seguridad

1. **Autenticación:** contraseñas con BCrypt, validación del formato de usuario y bloqueo tras tres
   intentos fallidos.
2. **Autorización:** un interceptor por rol protege `/cliente/**`, `/asesor/**`, `/cajero/**` y
   `/auditor/**`; cambiar la URL a mano lleva a la pantalla de acceso restringido.
3. **Protección de operaciones:** cada servicio verifica que la cuenta o la solicitud pertenezca al
   usuario, los reportes exigen el rol correcto, la sesión se renueva al iniciar sesión y expira a los
   20 minutos.

Además: consultas con `PreparedStatement`, validación de formularios en el navegador y en el servidor,
transacciones con rollback para operaciones de dinero, bloqueo de filas durante las transferencias,
cabeceras de seguridad en cada respuesta y bitácora de accesos y operaciones.
