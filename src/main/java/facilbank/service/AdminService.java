package facilbank.service;

import facilbank.dao.ClienteDAO;
import facilbank.dao.CuentaDAO;
import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cliente;
import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.model.Pagina;
import facilbank.model.Solicitud;
import facilbank.model.ValorEtiqueta;
import facilbank.util.Roles;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class AdminService {

    public static final List<String> ESTADOS_CUENTA = List.of("ACTIVA", "BLOQUEADA", "CERRADA");

    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final CuentaDAO cuentaDAO = DAOFactory.getCuentaDAO();
    private final SolicitudService solicitudService;
    private final RegistroActividad registro;

    public AdminService(SolicitudService solicitudService, RegistroActividad registro) {
        this.solicitudService = solicitudService;
        this.registro = registro;
    }

    public int totalUsuarios() {
        Filtro f = new Filtro();
        return usuarioDAO.contar(f);
    }

    public int totalTrabajadores() {
        return totalUsuarios() - usuarioDAO.contarPorRol(Roles.CLIENTE);
    }

    public int usuariosBloqueados() {
        Filtro f = new Filtro();
        f.setNivel("BLOQUEADO");
        return usuarioDAO.contar(f);
    }

    public int totalClientes() {
        return clienteDAO.contarTodos();
    }

    public int cuentasActivas() {
        return cuentaDAO.contarActivas();
    }

    public int solicitudesPendientes() {
        return solicitudService.contarPendientes();
    }

    public int solicitudesPorActivar() {
        return solicitudService.contarPorEstado(Solicitud.APROBADA);
    }

    public List<ValorEtiqueta> usuariosPorRol() {
        return usuarioDAO.conteoPorRol();
    }

    public List<ValorEtiqueta> cuentasPorTipo() {
        return cuentaDAO.conteoPorTipo();
    }

    public List<ValorEtiqueta> clientesNuevosPorMes() {
        return clienteDAO.nuevosPorMes(6);
    }

    public List<ValorEtiqueta> solicitudesPorEstado() {
        return solicitudService.conteoPorEstado();
    }

    public List<Solicitud> solicitudesRecientes() {
        Filtro f = new Filtro();
        f.setTamano(5);
        return solicitudService.buscar(f).getContenido();
    }

    public Pagina<Cliente> buscarClientes(Filtro filtro) {
        return new Pagina<>(clienteDAO.buscar(filtro), filtro.getPagina(), filtro.getTamano(), clienteDAO.contar(filtro));
    }

    public List<Cliente> clientesParaReporte(Filtro filtro) {
        filtro.setPagina(1);
        filtro.setTamano(100);
        return clienteDAO.buscar(filtro);
    }

    public Cliente obtenerCliente(int idCliente) {
        return clienteDAO.buscarPorId(idCliente).orElseThrow(() -> new NegocioException("El cliente no existe."));
    }

    public Optional<Solicitud> solicitudDeCliente(int idCliente) {
        return DAOFactory.getSolicitudDAO().buscarUltimaDeCliente(idCliente);
    }

    public List<Cuenta> cuentasDeCliente(int idCliente) {
        return cuentaDAO.listarPorCliente(idCliente);
    }

    public Pagina<Cuenta> buscarCuentas(Filtro filtro) {
        if (filtro.tieneNivel() && !ESTADOS_CUENTA.contains(filtro.getNivel())) {
            filtro.setNivel(null);
        }
        return new Pagina<>(cuentaDAO.buscarGlobal(filtro), filtro.getPagina(), filtro.getTamano(),
                cuentaDAO.contarGlobal(filtro));
    }

    public List<Cuenta> cuentasParaReporte(Filtro filtro) {
        filtro.setPagina(1);
        filtro.setTamano(100);
        return cuentaDAO.buscarGlobal(filtro);
    }

    public void cambiarEstadoCuenta(String numero, String estado, int idAdmin, String ip) {
        if (!ESTADOS_CUENTA.contains(estado)) {
            throw new NegocioException("Estado de cuenta no válido.");
        }
        Cuenta cuenta = cuentaDAO.buscarPorNumero(numero == null ? "" : numero.trim())
                .orElseThrow(() -> new NegocioException("La cuenta no existe."));
        if ("CERRADA".equals(cuenta.getEstado())) {
            throw new NegocioException("La cuenta " + cuenta.getNumeroCuenta() + " ya está cerrada.");
        }
        if ("CERRADA".equals(estado) && cuenta.getSaldo().signum() != 0) {
            throw new NegocioException("Para cerrar la cuenta su saldo debe ser S/ 0.00.");
        }
        cuentaDAO.actualizarEstado(cuenta.getIdCuenta(), estado);
        registro.registrar(idAdmin, "ESTADO_CUENTA", "Cuenta " + cuenta.getNumeroCuenta() + " pasó de "
                + cuenta.getEstado() + " a " + estado + " (administración)",
                "CERRADA".equals(estado) ? RegistroActividad.ALERTA : RegistroActividad.AVISO, ip);
    }
}
