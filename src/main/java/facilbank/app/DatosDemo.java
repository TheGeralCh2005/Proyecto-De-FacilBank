package facilbank.app;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import facilbank.util.Reloj;

import facilbank.dao.BitacoraDAO;
import facilbank.dao.ClienteDAO;
import facilbank.dao.CreditoDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.DAOException;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.NotificacionDAO;
import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cliente;
import facilbank.model.Credito;
import facilbank.model.Cuenta;
import facilbank.model.Estados;
import facilbank.model.Movimiento;
import facilbank.model.Notificacion;
import facilbank.model.Usuario;
import facilbank.service.AuthService;
import facilbank.service.CreditoService;
import facilbank.util.ConexionBD;
import facilbank.util.Roles;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.security.SecureRandom;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DatosDemo implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DatosDemo.class);

    private final AuthService authService;
    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final CreditoDAO creditoDAO = DAOFactory.getCreditoDAO();
    private final NotificacionDAO notificacionDAO = DAOFactory.getNotificacionDAO();
    private final BitacoraDAO bitacoraDAO = DAOFactory.getBitacoraDAO();
    private final SecureRandom aleatorio = new SecureRandom();

    public DatosDemo(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void run(String... args) {
        try {
            if (usuarioDAO.buscarPorUsername("admin1").isEmpty()) {
                crearUsuario("admin1", "Gerencia de Operaciones", Roles.ADMIN);
                LOG.info(">>> Usuario administrador creado: admin1 (clave 1234)");
            }
            if (usuarioDAO.buscarPorUsername("cliente1").isPresent()) {
                return;
            }
            Usuario asesor = crearUsuario("asesor1", "Carlos Vega Salinas", Roles.ASESOR);
            Usuario cajero = crearUsuario("cajero1", "Rosa Flores Díaz", Roles.CAJERO);
            crearUsuario("auditor1", "Miguel Ramos León", Roles.AUDITOR);

            Cliente ana = crearCliente("cliente1", datos("12345678", "Ana", "Torres Rojas",
                    "ana.torres@correo.com", "999888777", "Av. Los Maestros 145, Ica"));
            Cuenta anaAhorro = crearCuenta(ana, Estados.CUENTA_AHORRO, "1500.00", cajero.getIdUsuario());
            Cuenta anaCorriente = crearCuenta(ana, Estados.CUENTA_CORRIENTE, "3200.00", cajero.getIdUsuario());

            Cliente luis = crearCliente("cliente2", datos("87654321", "Luis", "Mendoza Paredes",
                    "luis.mendoza@correo.com", "988777666", "Calle Lima 230, Ica"));
            Cuenta luisAhorro = crearCuenta(luis, Estados.CUENTA_AHORRO, "800.00", cajero.getIdUsuario());

            Cliente sofia = crearCliente("cliente3", datos("45612378", "Sofía", "Quispe Alarcón",
                    "sofia.quispe@correo.com", "977666555", "Urb. San Isidro 12, Ica"));
            Cuenta sofiaAhorro = crearCuenta(sofia, Estados.CUENTA_AHORRO, "5400.00", cajero.getIdUsuario());

            historial(anaAhorro, cajero.getIdUsuario(), 14);
            historial(anaCorriente, cajero.getIdUsuario(), 10);
            historial(luisAhorro, cajero.getIdUsuario(), 9);
            historial(sofiaAhorro, cajero.getIdUsuario(), 12);

            crearCredito(luis, "5000.00", 12, "SOLICITADO", null, null);
            crearCredito(sofia, "12000.00", 24, "EN_EVALUACION", asesor.getIdUsuario(),
                    "Cliente con ingresos estables. Pendiente verificar sustento de ingresos.");
            Credito aprobado = crearCredito(ana, "8000.00", 18, "APROBADO", asesor.getIdUsuario(),
                    "Historial de pagos correcto. Capacidad de pago suficiente.");

            notificacionDAO.insertar(new Notificacion(ana.getIdCliente(),
                    "Tu crédito de S/ 8,000.00 fue aprobado. Tu cuota aproximada es de S/ "
                            + aprobado.cuotaMensual() + ".", "CREDITO"));
            notificacionDAO.insertar(new Notificacion(sofia.getIdCliente(),
                    "Tu solicitud de crédito de S/ 12,000.00 ya está en evaluación.", "CREDITO"));

            bitacoraDAO.insertar(cajero.getIdUsuario(), "APERTURA_JORNADA",
                    "Inicio de operaciones en ventanilla", "INFO", "127.0.0.1");
            bitacoraDAO.insertar(asesor.getIdUsuario(), "CREDITO_APROBADO",
                    "Crédito #" + aprobado.getIdCredito() + " de " + ana.getNombreCompleto()
                            + ": EN_EVALUACION a APROBADO", "INFO", "127.0.0.1");

            LOG.info(">>> FacilBank listo. Usuarios de prueba, todos con la clave 1234:");
            LOG.info(">>> cliente1, cliente2, cliente3, asesor1, cajero1, auditor1 y admin1");
        } catch (DAOException e) {
            LOG.warn(">>> No se pudieron crear los datos de prueba. "
                    + "Revise que ejecutó sql/schema.sql y que db.properties es correcto.");
            throw e;
        }
    }

    private Usuario crearUsuario(String username, String nombreCompleto, String rol) {
        Optional<Usuario> existente = usuarioDAO.buscarPorUsername(username);
        if (existente.isPresent()) {
            return existente.get();
        }
        Usuario u = new Usuario();
        u.setUsername(username);
        u.setNombreCompleto(nombreCompleto);
        u.setPasswordHash(authService.encriptar("1234"));
        u.setRol(rol);
        usuarioDAO.insertar(u);
        return u;
    }

    private Cliente crearCliente(String username, Cliente datos) {
        Usuario u = crearUsuario(username, datos.getNombreCompleto(), Roles.CLIENTE);
        datos.setIdUsuario(u.getIdUsuario());
        clienteDAO.insertar(datos);
        return datos;
    }

    private Cliente datos(String dni, String nombres, String apellidos, String email, String telefono,
                          String direccion) {
        Cliente c = new Cliente(0, dni, nombres, apellidos, email, telefono);
        c.setDireccion(direccion);
        return c;
    }

    private Cuenta crearCuenta(Cliente cliente, String tipo, String saldoInicial, int idCajero) {
        Cuenta cuenta = new Cuenta(cliente.getIdCliente(), cuentaDAO.siguienteNumeroCuenta(), tipo);
        cuenta.depositar(new BigDecimal(saldoInicial));
        cuentaDAO.insertar(cuenta);
        Movimiento apertura = new Movimiento(cuenta.getIdCuenta(), "DEPOSITO", cuenta.getSaldo(),
                "Depósito de apertura");
        apertura.setSaldoPosterior(cuenta.getSaldo());
        apertura.setNumeroComprobante(movimientoDAO.siguienteComprobante());
        apertura.setIdUsuarioRegistra(idCajero);
        movimientoDAO.insertar(apertura);
        fechar(apertura.getIdMovimiento(), Reloj.ahora().minusMonths(5).minusDays(2));
        return cuenta;
    }

    private void historial(Cuenta cuenta, int idCajero, int cantidad) {
        List<String> servicios = List.of("Luz", "Agua", "Telefonía", "Internet");
        BigDecimal saldo = cuenta.getSaldo();
        for (int i = cantidad; i >= 1; i--) {
            LocalDateTime fecha = Reloj.ahora().minusDays(i * 11L).withHour(9 + aleatorio.nextInt(9));
            boolean ingreso = aleatorio.nextInt(10) < 4;
            BigDecimal monto = new BigDecimal(60 + aleatorio.nextInt(900) + ".00");
            if (!ingreso && saldo.compareTo(monto) <= 0) {
                ingreso = true;
            }
            Movimiento m;
            if (ingreso) {
                saldo = saldo.add(monto);
                m = new Movimiento(cuenta.getIdCuenta(), "DEPOSITO", monto, "Depósito en ventanilla");
                m.setNumeroComprobante(movimientoDAO.siguienteComprobante());
                m.setIdUsuarioRegistra(idCajero);
            } else if (aleatorio.nextBoolean()) {
                saldo = saldo.subtract(monto);
                String servicio = servicios.get(aleatorio.nextInt(servicios.size()));
                m = new Movimiento(cuenta.getIdCuenta(), "PAGO_SERVICIO", monto,
                        "Pago de " + servicio + " - suministro " + (10000 + aleatorio.nextInt(89999)));
            } else {
                saldo = saldo.subtract(monto);
                m = new Movimiento(cuenta.getIdCuenta(), "RETIRO", monto, "Retiro en ventanilla");
                m.setNumeroComprobante(movimientoDAO.siguienteComprobante());
                m.setIdUsuarioRegistra(idCajero);
            }
            m.setSaldoPosterior(saldo);
            movimientoDAO.insertar(m);
            fechar(m.getIdMovimiento(), fecha);
        }
        actualizarSaldo(cuenta.getIdCuenta(), saldo);
    }

    private Credito crearCredito(Cliente cliente, String monto, int plazo, String estado,
                                 Integer idAsesor, String observaciones) {
        Credito c = new Credito();
        c.setIdCliente(cliente.getIdCliente());
        c.setMonto(new BigDecimal(monto));
        c.setPlazoMeses(plazo);
        c.setTasaAnual(CreditoService.TASA_REFERENCIAL);
        creditoDAO.insertar(c);
        if (!"SOLICITADO".equals(estado)) {
            c.setEstado(estado);
            c.setIdAsesor(idAsesor);
            c.setObservaciones(observaciones);
            c.setFechaEvaluacion(Reloj.ahora().minusDays(3));
            creditoDAO.actualizarEvaluacion(c);
        }
        c.setClienteNombre(cliente.getNombreCompleto());
        return c;
    }

    private void fechar(int idMovimiento, LocalDateTime fecha) {
        ejecutar("UPDATE movimiento SET fecha = ? WHERE id_movimiento = ?", ps -> {
            ps.setTimestamp(1, Timestamp.valueOf(fecha));
            ps.setInt(2, idMovimiento);
        });
    }

    private void actualizarSaldo(int idCuenta, BigDecimal saldo) {
        ejecutar("UPDATE cuenta SET saldo = ? WHERE id_cuenta = ?", ps -> {
            ps.setBigDecimal(1, saldo);
            ps.setInt(2, idCuenta);
        });
    }

    @FunctionalInterface
    private interface Parametros { void aplicar(PreparedStatement ps) throws SQLException; }

    private void ejecutar(String sql, Parametros parametros) {
        try {
            Connection conn = ConexionBD.getInstancia().getConexion();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                parametros.aplicar(ps);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al preparar los datos de prueba", e);
        }
    }
}
