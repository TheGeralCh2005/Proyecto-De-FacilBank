package facilbank.service;

import facilbank.dao.ClienteDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.NotificacionDAO;
import facilbank.dao.SolicitudDAO;
import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cliente;
import facilbank.model.Cuenta;
import facilbank.model.Estados;
import facilbank.model.Filtro;
import facilbank.model.Movimiento;
import facilbank.model.Notificacion;
import facilbank.model.Pagina;
import facilbank.model.PersonaReniec;
import facilbank.model.RegistroCliente;
import facilbank.model.Solicitud;
import facilbank.model.Usuario;
import facilbank.model.ValorEtiqueta;
import facilbank.util.Roles;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SolicitudService {

    public static final List<String> ESTADOS =
            List.of(Solicitud.PENDIENTE, Solicitud.APROBADA, Solicitud.ACTIVA, Solicitud.RECHAZADA);
    private static final BigDecimal DEPOSITO_MAXIMO = new BigDecimal("50000");
    private static final String SOLICITUD = "Solicitud ";

    private final SolicitudDAO solicitudDAO = DAOFactory.getSolicitudDAO();
    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final NotificacionDAO notificacionDAO = DAOFactory.getNotificacionDAO();
    private final AuthService authService;
    private final RegistroActividad registro;
    private final ReniecService reniecService;

    public SolicitudService(AuthService authService, RegistroActividad registro, ReniecService reniecService) {
        this.authService = authService;
        this.registro = registro;
        this.reniecService = reniecService;
    }

    public boolean reniecConfigurado() {
        return reniecService.isConfigurado();
    }

    public Solicitud verificarReniec(int idSolicitud, int idUsuario, String ip) {
        Solicitud s = obtener(idSolicitud);
        if (!s.isPendiente()) {
            throw new NegocioException("Solo se verifica la identidad de solicitudes pendientes.");
        }
        PersonaReniec persona = reniecService.consultar(s.getCliente().getDni());
        boolean coincide = reniecService.coincide(s.getCliente().getNombres(), s.getCliente().getApellidos(), persona);
        solicitudDAO.registrarVerificacion(idSolicitud, persona.getNombreCompleto(), coincide, idUsuario);
        registro.registrar(idUsuario, coincide ? "RENIEC_CONFORME" : "RENIEC_NO_COINCIDE",
                SOLICITUD + s.getCodigo() + ": DNI " + s.getCliente().getDni() + " registrado en RENIEC como "
                        + persona.getNombreCompleto() + (coincide ? " (coincide)" : "; el solicitante declaró "
                        + s.getCliente().getNombreCompleto()),
                coincide ? RegistroActividad.INFO : RegistroActividad.ALERTA, ip);
        return obtener(idSolicitud);
    }

    public Solicitud registrar(RegistroCliente datos, String ip) {
        validar(datos);
        Usuario usuario = new Usuario();
        usuario.setUsername(datos.getUsername());
        usuario.setNombreCompleto(datos.getNombres() + " " + datos.getApellidos());
        usuario.setPasswordHash(authService.encriptar(datos.getPassword()));
        usuario.setRol(Roles.CLIENTE);
        Cliente cliente = new Cliente(0, datos.getDni(), datos.getNombres(), datos.getApellidos(),
                datos.getEmail(), datos.getTelefono());
        cliente.setDireccion(datos.getDireccion().isEmpty() ? null : datos.getDireccion());
        Solicitud solicitud = new Solicitud();
        solicitud.setTipoCuenta(datos.getTipoCuenta());
        Transacciones.ejecutar(conn -> {
            usuarioDAO.insertar(conn, usuario);
            cliente.setIdUsuario(usuario.getIdUsuario());
            clienteDAO.insertar(conn, cliente);
            solicitud.setIdCliente(cliente.getIdCliente());
            solicitudDAO.insertar(conn, solicitud);
        });
        registro.registrar(usuario.getIdUsuario(), "REGISTRO_WEB",
                SOLICITUD + solicitud.getCodigo() + " de " + cliente.getNombreCompleto() + " (DNI "
                        + cliente.getDni() + ")", RegistroActividad.INFO, ip);
        return obtenerPorCodigo(solicitud.getCodigo());
    }

    private void validar(RegistroCliente d) {
        if (!d.getDni().matches("\\d{8}")) {
            throw new NegocioException("El DNI debe tener 8 dígitos.");
        }
        if (!d.getNombres().matches("[\\p{L} '.-]{2,80}") || !d.getApellidos().matches("[\\p{L} '.-]{2,80}")) {
            throw new NegocioException("Escribe tus nombres y apellidos solo con letras.");
        }
        if (!d.getEmail().matches("[^@\\s]{1,64}@[^@\\s]+\\.[a-zA-Z]{2,}") || d.getEmail().length() > 100) {
            throw new NegocioException("El correo electrónico no es válido.");
        }
        if (!d.getTelefono().matches("9\\d{8}")) {
            throw new NegocioException("El celular debe tener 9 dígitos y empezar con 9.");
        }
        if (d.getDireccion().length() > 150) {
            throw new NegocioException("La dirección no puede superar los 150 caracteres.");
        }
        if (!CajeroService.TIPOS_CUENTA.contains(d.getTipoCuenta())) {
            throw new NegocioException("Elige el tipo de cuenta que deseas abrir.");
        }
        if (!d.getUsername().matches("[a-z0-9._]{4,30}")) {
            throw new NegocioException("El usuario debe tener de 4 a 30 caracteres: letras, números, punto o guion bajo.");
        }
        validarClave(d);
        if (!d.isAcepta()) {
            throw new NegocioException("Debes aceptar el tratamiento de tus datos personales.");
        }
        if (clienteDAO.buscarPorDni(d.getDni()).isPresent()) {
            throw new NegocioException("Ya existe un cliente registrado con ese DNI. Si ya te registraste, consulta tu solicitud.");
        }
        if (clienteDAO.existeEmail(d.getEmail(), 0)) {
            throw new NegocioException("Ese correo ya está registrado.");
        }
        if (usuarioDAO.existeUsername(d.getUsername())) {
            throw new NegocioException("Ese nombre de usuario ya está en uso. Elige otro.");
        }
    }

    private void validarClave(RegistroCliente d) {
        String clave = d.getPassword();
        if (clave.length() < 8 || clave.length() > 64 || !clave.matches(".*[A-Za-z].*") || !clave.matches(".*\\d.*")) {
            throw new NegocioException("La contraseña debe tener entre 8 y 64 caracteres, con letras y números.");
        }
        if (clave.toLowerCase().contains(d.getUsername()) || clave.contains(d.getDni())) {
            throw new NegocioException("La contraseña no puede contener tu usuario ni tu DNI.");
        }
        if (!clave.equals(d.getConfirmacion())) {
            throw new NegocioException("Las contraseñas no coinciden.");
        }
    }

    public Solicitud consultar(String codigo, String dni) {
        String c = codigo == null ? "" : codigo.trim().toUpperCase();
        String documento = dni == null ? "" : dni.trim();
        if (!c.matches("SOL-\\d{4}-\\d{6}") || !documento.matches("\\d{8}")) {
            throw new NegocioException("Revisa el código de solicitud y el DNI.");
        }
        Solicitud s = solicitudDAO.buscarPorCodigo(c)
                .orElseThrow(() -> new NegocioException("No encontramos una solicitud con esos datos."));
        if (!s.getCliente().getDni().equals(documento)) {
            throw new NegocioException("No encontramos una solicitud con esos datos.");
        }
        return s;
    }

    public Solicitud obtenerPorCodigo(String codigo) {
        return solicitudDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new NegocioException("La solicitud no existe."));
    }

    public Solicitud obtener(int idSolicitud) {
        return solicitudDAO.buscarPorId(idSolicitud)
                .orElseThrow(() -> new NegocioException("La solicitud no existe."));
    }

    public Pagina<Solicitud> buscar(Filtro filtro) {
        if (filtro.tieneTipo() && !ESTADOS.contains(filtro.getTipo())) {
            filtro.setTipo(null);
        }
        return new Pagina<>(solicitudDAO.buscar(filtro), filtro.getPagina(), filtro.getTamano(),
                solicitudDAO.contar(filtro));
    }

    public List<Solicitud> paraReporte(Filtro filtro) {
        filtro.setPagina(1);
        filtro.setTamano(100);
        return solicitudDAO.buscar(filtro);
    }

    public int contarPendientes() {
        return solicitudDAO.contarPorEstado(Solicitud.PENDIENTE);
    }

    public int contarPorEstado(String estado) {
        return solicitudDAO.contarPorEstado(estado);
    }

    public List<ValorEtiqueta> conteoPorEstado() {
        return solicitudDAO.conteoPorEstado();
    }

    public String siguienteNumeroCuenta() {
        return cuentaDAO.siguienteNumeroCuenta();
    }

    public void aprobar(int idSolicitud, int idRevisor, String observacion, String ip) {
        String nota = limpiar(observacion);
        Solicitud[] actual = new Solicitud[1];
        Transacciones.ejecutar(conn -> {
            Solicitud s = bloquear(conn, idSolicitud);
            if (!s.isPendiente()) {
                throw new NegocioException("Solo se pueden aprobar solicitudes pendientes.");
            }
            if (reniecService.isConfigurado() && !s.isIdentidadConfirmada()) {
                throw new NegocioException(s.isVerificadaReniec()
                        ? "Los datos no coinciden con RENIEC: no se puede aprobar. Rechaza la solicitud indicando el motivo."
                        : "Primero verifica la identidad del solicitante con RENIEC.");
            }
            solicitudDAO.registrarRevision(conn, idSolicitud, Solicitud.APROBADA, nota, idRevisor);
            notificacionDAO.insertar(conn, new Notificacion(s.getIdCliente(),
                    "Tu solicitud " + s.getCodigo() + " fue aprobada. Estamos creando tu cuenta.", "CUENTA"));
            actual[0] = s;
        });
        registro.registrar(idRevisor, "SOLICITUD_APROBADA", SOLICITUD + actual[0].getCodigo() + " de "
                + actual[0].getCliente().getNombreCompleto() + " aprobada", RegistroActividad.INFO, ip);
    }

    public void rechazar(int idSolicitud, int idRevisor, String motivo, String ip) {
        String razon = limpiar(motivo);
        if (razon == null || razon.length() < 10) {
            throw new NegocioException("Indica el motivo del rechazo (al menos 10 caracteres).");
        }
        Solicitud[] actual = new Solicitud[1];
        Transacciones.ejecutar(conn -> {
            Solicitud s = bloquear(conn, idSolicitud);
            if (!s.isPendiente() && !s.isAprobada()) {
                throw new NegocioException("Esta solicitud ya fue cerrada y no se puede rechazar.");
            }
            solicitudDAO.registrarRevision(conn, idSolicitud, Solicitud.RECHAZADA, razon, idRevisor);
            notificacionDAO.insertar(conn, new Notificacion(s.getIdCliente(),
                    "Tu solicitud " + s.getCodigo() + " fue rechazada. Motivo: " + razon, "CUENTA"));
            actual[0] = s;
        });
        registro.registrar(idRevisor, "SOLICITUD_RECHAZADA", SOLICITUD + actual[0].getCodigo() + " de "
                + actual[0].getCliente().getNombreCompleto() + " rechazada: " + razon, RegistroActividad.AVISO, ip);
    }

    public Cuenta activar(int idSolicitud, int idRevisor, String tipoCuenta, BigDecimal deposito, String ip) {
        if (!CajeroService.TIPOS_CUENTA.contains(tipoCuenta)) {
            throw new NegocioException("Selecciona el tipo de cuenta.");
        }
        BigDecimal monto = deposito == null ? BigDecimal.ZERO : deposito.setScale(2, RoundingMode.HALF_UP);
        if (monto.signum() < 0 || monto.compareTo(DEPOSITO_MAXIMO) > 0) {
            throw new NegocioException("El depósito de apertura debe estar entre S/ 0.00 y S/ 50,000.00.");
        }
        Cuenta[] creada = new Cuenta[1];
        Solicitud[] actual = new Solicitud[1];
        Transacciones.ejecutar(conn -> {
            Solicitud s = bloquear(conn, idSolicitud);
            if (!s.isAprobada()) {
                throw new NegocioException("Primero aprueba la solicitud; luego podrás crear y activar la cuenta.");
            }
            try (PreparedStatement lock = conn.prepareStatement("LOCK TABLE cuenta IN SHARE ROW EXCLUSIVE MODE")) {
                lock.execute();
            }
            Cuenta cuenta = new Cuenta(s.getIdCliente(), cuentaDAO.siguienteNumeroCuenta(conn), tipoCuenta);
            cuentaDAO.insertar(conn, cuenta);
            if (monto.signum() > 0) {
                cuenta.depositar(monto);
                cuentaDAO.actualizarSaldo(conn, cuenta.getIdCuenta(), cuenta.getSaldo());
                Movimiento apertura = new Movimiento(cuenta.getIdCuenta(), Estados.DEPOSITO, monto, "Depósito de apertura");
                apertura.setSaldoPosterior(cuenta.getSaldo());
                apertura.setNumeroComprobante(movimientoDAO.siguienteComprobante());
                apertura.setIdUsuarioRegistra(idRevisor);
                movimientoDAO.insertar(conn, apertura);
            }
            solicitudDAO.registrarActivacion(conn, idSolicitud, cuenta.getIdCuenta(), idRevisor);
            String tipo = Estados.CUENTA_CORRIENTE.equals(tipoCuenta) ? "corriente" : "de ahorro";
            notificacionDAO.insertar(conn, new Notificacion(s.getIdCliente(),
                    "¡Bienvenido a FacilBank! Tu cuenta " + tipo + " " + cuenta.getNumeroCuenta()
                            + " fue aprobada y ya está activa.", "CUENTA"));
            creada[0] = cuenta;
            actual[0] = s;
        });
        registro.registrar(idRevisor, "CUENTA_ACTIVADA", SOLICITUD + actual[0].getCodigo() + ": cuenta "
                + creada[0].getNumeroCuenta() + " activada para " + actual[0].getCliente().getNombreCompleto()
                + (monto.signum() > 0 ? " con depósito de S/ " + monto : ""), RegistroActividad.INFO, ip);
        return creada[0];
    }

    private Solicitud bloquear(java.sql.Connection conn, int idSolicitud) {
        return solicitudDAO.buscarPorIdBloqueando(conn, idSolicitud)
                .orElseThrow(() -> new NegocioException("La solicitud no existe."));
    }

    private String limpiar(String texto) {
        if (texto == null || texto.isBlank()) return null;
        String t = texto.trim();
        return t.length() > 300 ? t.substring(0, 300) : t;
    }
}
