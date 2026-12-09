package facilbank.service;

import facilbank.dao.ClienteDAO;
import facilbank.dao.RolDAO;
import facilbank.dao.SolicitudDAO;
import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cliente;
import facilbank.model.Rol;
import facilbank.model.Solicitud;
import facilbank.model.Usuario;
import facilbank.util.Roles;
import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    public static final int MAX_INTENTOS = 3;
    private static final String MSG_CREDENCIALES = "Usuario o contraseña incorrectos";

    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SolicitudDAO solicitudDAO = DAOFactory.getSolicitudDAO();
    private final RolDAO rolDAO = DAOFactory.getRolDAO();
    private final RegistroActividad registro;
    private final PermisoService permisoService;

    public AuthService(RegistroActividad registro, PermisoService permisoService) {
        this.registro = registro;
        this.permisoService = permisoService;
    }

    public String encriptar(String clave) {
        return encoder.encode(clave);
    }

    public boolean coincide(String clave, String hash) {
        return encoder.matches(clave, hash);
    }

    public UsuarioAutenticado iniciarSesion(String username, String password, String ip) {
        String usuario = normalizar(username, password);
        Usuario u = buscarUsuario(usuario, ip);
        verificarEstado(u, ip);
        verificarClave(u, password, ip);
        usuarioDAO.reiniciarIntentos(u.getIdUsuario());
        verificarAcceso(u, ip);
        usuarioDAO.registrarAcceso(u.getIdUsuario());
        registro.registrar(u.getIdUsuario(), "LOGIN", "Inicio de sesión correcto", RegistroActividad.INFO, ip);
        return construirSesion(u);
    }

    private String normalizar(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new NegocioException("Ingrese usuario y contraseña");
        }
        String usuario = username.trim().toLowerCase();
        if (!usuario.matches("[a-z0-9._-]{3,50}")) {
            throw new NegocioException(MSG_CREDENCIALES);
        }
        return usuario;
    }

    private Usuario buscarUsuario(String usuario, String ip) {
        return usuarioDAO.buscarPorUsername(usuario).orElseThrow(() -> {
            registro.registrar(null, "LOGIN_FALLIDO", "Usuario inexistente: " + usuario,
                    RegistroActividad.AVISO, ip);
            return new NegocioException(MSG_CREDENCIALES);
        });
    }

    private void verificarAcceso(Usuario u, String ip) {
        if (Roles.CLIENTE.equals(u.getRol())) {
            Optional<Cliente> cliente = clienteDAO.buscarPorUsuario(u.getIdUsuario());
            Optional<Solicitud> solicitud = cliente.flatMap(c -> solicitudDAO.buscarUltimaDeCliente(c.getIdCliente()));
            if (solicitud.isPresent() && !solicitud.get().isActiva()) {
                registro.registrar(u.getIdUsuario(), "LOGIN_SOLICITUD",
                        "Ingreso con solicitud " + solicitud.get().getCodigo() + " en estado "
                                + solicitud.get().getEstado(), RegistroActividad.INFO, ip);
                throw new SolicitudPendienteException(solicitud.get().getCodigo());
            }
        }
        if (permisoService.inicioDe(u.getRol()).isEmpty()) {
            registro.registrar(u.getIdUsuario(), "LOGIN_SIN_PERMISOS",
                    "El rol " + u.getRol() + " no tiene funciones activas", RegistroActividad.AVISO, ip);
            throw new NegocioException("Tu perfil no tiene funciones habilitadas. Comunícate con el administrador.");
        }
    }

    private void verificarEstado(Usuario u, String ip) {
        if (!u.isActivo()) {
            registro.registrar(u.getIdUsuario(), "LOGIN_INACTIVO",
                    "Intento de acceso con usuario desactivado", RegistroActividad.AVISO, ip);
            throw new NegocioException("Tu usuario está desactivado. Comunícate con el banco.");
        }
        if (u.isBloqueado()) {
            registro.registrar(u.getIdUsuario(), "LOGIN_BLOQUEADO",
                    "Intento de acceso con usuario bloqueado", RegistroActividad.ALERTA, ip);
            throw new NegocioException(u.getIntentosFallidos() >= MAX_INTENTOS
                    ? "Usuario bloqueado tras " + MAX_INTENTOS + " intentos fallidos. Comuníquese con el banco."
                    : "Tu usuario fue bloqueado por el banco. Comunícate con la agencia.");
        }
    }

    private void verificarClave(Usuario u, String password, String ip) {
        if (encoder.matches(password, u.getPasswordHash())) {
            return;
        }
        usuarioDAO.registrarIntentoFallido(u.getIdUsuario(), MAX_INTENTOS);
        int intentos = u.getIntentosFallidos() + 1;
        String nivel = intentos >= MAX_INTENTOS ? RegistroActividad.ALERTA : RegistroActividad.AVISO;
        registro.registrar(u.getIdUsuario(), "LOGIN_FALLIDO",
                "Contraseña incorrecta (intento " + intentos + " de " + MAX_INTENTOS + ")", nivel, ip);
        throw new NegocioException(MSG_CREDENCIALES);
    }

    private UsuarioAutenticado construirSesion(Usuario u) {
        Integer idCliente = null;
        String nombre = u.getNombreCompleto();
        if (Roles.CLIENTE.equals(u.getRol())) {
            Cliente cliente = clienteDAO.buscarPorUsuario(u.getIdUsuario())
                    .orElseThrow(() -> new NegocioException("El usuario no tiene un cliente asociado"));
            idCliente = cliente.getIdCliente();
            if (nombre == null || nombre.isBlank()) {
                nombre = cliente.getNombreCompleto();
            }
        }
        if (nombre == null || nombre.isBlank()) {
            nombre = u.getUsername();
        }
        String etiqueta = rolDAO.buscarPorNombre(u.getRol()).map(Rol::getEtiqueta).orElse(u.getRol());
        return new UsuarioAutenticado(u.getIdUsuario(), u.getRol(), etiqueta, nombre, u.getIniciales(),
                u.getFotoPerfil(), idCliente);
    }
}
