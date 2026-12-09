package facilbank.service;

import facilbank.dao.ClienteDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.MovimientoDAO;
import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.AltaCliente;
import facilbank.model.Cliente;
import facilbank.model.Estados;
import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.model.Movimiento;
import facilbank.model.Pagina;
import facilbank.model.Usuario;
import facilbank.util.Roles;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CajeroService {

    public static final List<String> TIPOS_CUENTA = List.of(Estados.CUENTA_AHORRO, Estados.CUENTA_CORRIENTE);

    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();
    private final MovimientoDAO movimientoDAO = DAOFactory.getMovimientoDAO();
    private final AuthService authService;
    private final RegistroActividad registro;

    public CajeroService(AuthService authService, RegistroActividad registro) {
        this.authService = authService;
        this.registro = registro;
    }

    public Cliente registrarCliente(int idCajero, AltaCliente alta) {
        validar(alta);
        Usuario usuario = crearUsuario(alta);
        Cliente cliente = new Cliente(usuario.getIdUsuario(), alta.getDni(), alta.getNombres(),
                alta.getApellidos(), alta.getEmail(), alta.getTelefono());
        cliente.setDireccion(alta.getDireccion());
        clienteDAO.insertar(cliente);
        cliente.setUsername(usuario.getUsername());

        Cuenta cuenta = new Cuenta(cliente.getIdCliente(), cuentaDAO.siguienteNumeroCuenta(), alta.getTipoCuenta());
        cuentaDAO.insertar(cuenta);
        depositarApertura(idCajero, cuenta, alta.getMontoInicial());
        registro.registrar(idCajero, "ALTA_CLIENTE",
                "Cliente " + cliente.getNombreCompleto() + " (DNI " + cliente.getDni()
                        + ") con cuenta " + cuenta.getNumeroCuenta(), RegistroActividad.INFO, null);
        return cliente;
    }

    private void validar(AltaCliente alta) {
        if (!alta.getDni().matches("\\d{8}")) {
            throw new NegocioException("El DNI debe tener 8 dígitos");
        }
        if (alta.getNombres().length() < 2 || alta.getApellidos().length() < 2) {
            throw new NegocioException("Ingrese los nombres y apellidos del cliente");
        }
        if (alta.getEmail() != null && !alta.getEmail().matches("[^@\\s]+@[^@\\s]+\\.[a-zA-Z]{2,}")) {
            throw new NegocioException("El correo no tiene un formato válido");
        }
        if (alta.getTelefono() != null && !alta.getTelefono().matches("\\d{6,15}")) {
            throw new NegocioException("El teléfono debe tener solo dígitos");
        }
        if (!TIPOS_CUENTA.contains(alta.getTipoCuenta())) {
            throw new NegocioException("Seleccione el tipo de cuenta");
        }
        if (alta.getMontoInicial().signum() < 0) {
            throw new NegocioException("El monto inicial no puede ser negativo");
        }
        if (clienteDAO.buscarPorDni(alta.getDni()).isPresent()) {
            throw new NegocioException("Ya existe un cliente registrado con ese DNI");
        }
    }

    private Usuario crearUsuario(AltaCliente alta) {
        Usuario usuario = new Usuario();
        usuario.setUsername(generarUsername(alta.getNombres(), alta.getApellidos(), alta.getDni()));
        usuario.setNombreCompleto(alta.getNombres() + " " + alta.getApellidos());
        usuario.setPasswordHash(authService.encriptar(alta.getDni()));
        usuario.setRol(Roles.CLIENTE);
        usuarioDAO.insertar(usuario);
        return usuario;
    }

    private void depositarApertura(int idCajero, Cuenta cuenta, BigDecimal monto) {
        if (monto.signum() <= 0) {
            return;
        }
        cuenta.depositar(monto);
        Movimiento apertura = new Movimiento(cuenta.getIdCuenta(), Estados.DEPOSITO, monto, "Depósito de apertura");
        apertura.setSaldoPosterior(cuenta.getSaldo());
        apertura.setNumeroComprobante(movimientoDAO.siguienteComprobante());
        apertura.setIdUsuarioRegistra(idCajero);
        Transacciones.ejecutar(conn -> {
            cuentaDAO.actualizarSaldo(conn, cuenta.getIdCuenta(), cuenta.getSaldo());
            movimientoDAO.insertar(conn, apertura);
        });
    }

    public Cuenta abrirCuenta(int idCajero, int idCliente, String tipoCuenta) {
        if (!TIPOS_CUENTA.contains(tipoCuenta)) {
            throw new NegocioException("Seleccione el tipo de cuenta");
        }
        Cliente cliente = clienteDAO.buscarPorId(idCliente)
                .orElseThrow(() -> new NegocioException("El cliente no existe"));
        Cuenta cuenta = new Cuenta(cliente.getIdCliente(), cuentaDAO.siguienteNumeroCuenta(), tipoCuenta);
        cuentaDAO.insertar(cuenta);
        registro.registrar(idCajero, "ALTA_CUENTA",
                "Cuenta " + cuenta.getNumeroCuenta() + " para " + cliente.getNombreCompleto(),
                RegistroActividad.INFO, null);
        return cuenta;
    }

    public void cambiarEstadoCuenta(int idCajero, String numeroCuenta, String estado) {
        if (!List.of("ACTIVA", "BLOQUEADA").contains(estado)) {
            throw new NegocioException("Estado de cuenta no válido");
        }
        Cuenta cuenta = buscarCuenta(numeroCuenta);
        cuentaDAO.actualizarEstado(cuenta.getIdCuenta(), estado);
        registro.registrar(idCajero, "ESTADO_CUENTA",
                "Cuenta " + cuenta.getNumeroCuenta() + " pasó a " + estado, RegistroActividad.AVISO, null);
    }

    public Cuenta buscarCuenta(String numeroCuenta) {
        if (numeroCuenta == null || numeroCuenta.isBlank()) {
            throw new NegocioException("Indique el número de cuenta");
        }
        return cuentaDAO.buscarPorNumero(numeroCuenta.trim())
                .orElseThrow(() -> new NegocioException("No se encontró la cuenta " + numeroCuenta.trim()));
    }

    public Cliente buscarClienteDeCuenta(Cuenta cuenta) {
        return clienteDAO.buscarPorId(cuenta.getIdCliente())
                .orElseThrow(() -> new NegocioException("El cliente de la cuenta no existe"));
    }

    public List<Movimiento> movimientosDeCuenta(Cuenta cuenta) {
        return movimientoDAO.listarPorCuenta(cuenta.getIdCuenta());
    }

    public Pagina<Cliente> buscarClientes(Filtro filtro) {
        List<Cliente> contenido = clienteDAO.buscar(filtro);
        return new Pagina<>(contenido, filtro.getPagina(), filtro.getTamano(), clienteDAO.contar(filtro));
    }

    public Movimiento comprobante(int idMovimiento) {
        return movimientoDAO.buscarPorId(idMovimiento)
                .orElseThrow(() -> new NegocioException("El comprobante no existe"));
    }

    public List<Movimiento> operacionesDelDia(int idCajero) {
        return movimientoDAO.listarDelDiaPorUsuario(idCajero);
    }

    public BigDecimal depositosDelDia(int idCajero) {
        return movimientoDAO.totalDelDia("DEPOSITO", idCajero);
    }

    public BigDecimal retirosDelDia(int idCajero) {
        return movimientoDAO.totalDelDia("RETIRO", idCajero);
    }

    public int operacionesContadasDelDia(int idCajero) {
        return movimientoDAO.contarDelDia(idCajero);
    }

    public int totalClientes() {
        return clienteDAO.contarTodos();
    }

    private String generarUsername(String nombres, String apellidos, String dni) {
        String base = (limpiar(nombres).charAt(0) + limpiar(apellidos));
        if (base.length() > 12) base = base.substring(0, 12);
        String candidato = base;
        int sufijo = 1;
        while (usuarioDAO.existeUsername(candidato)) {
            candidato = base + sufijo;
            sufijo++;
            if (sufijo > 50) {
                candidato = base + dni;
                break;
            }
        }
        return candidato;
    }

    private String limpiar(String texto) {
        String normalizado = Normalizer.normalize(texto.trim().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-z]", "");
        return normalizado.isEmpty() ? "usuario" : normalizado;
    }
}
