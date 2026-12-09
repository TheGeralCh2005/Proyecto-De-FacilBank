package facilbank.service;

import facilbank.dao.RolDAO;
import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Filtro;
import facilbank.model.Pagina;
import facilbank.model.Rol;
import facilbank.model.Usuario;
import facilbank.model.UsuarioForm;
import facilbank.util.Roles;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class UsuarioAdminService {

    public static final List<String> ESTADOS =
            List.of("ACTIVO", "PENDIENTE", "POR_ACTIVAR", "RECHAZADO", "BLOQUEADO", "INACTIVO");
    private static final String USUARIO = "Usuario ";

    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();
    private final RolDAO rolDAO = DAOFactory.getRolDAO();
    private final AuthService authService;
    private final RegistroActividad registro;

    public UsuarioAdminService(AuthService authService, RegistroActividad registro) {
        this.authService = authService;
        this.registro = registro;
    }

    public Pagina<Usuario> buscar(Filtro filtro) {
        if (filtro.tieneNivel() && !ESTADOS.contains(filtro.getNivel())) {
            filtro.setNivel(null);
        }
        return new Pagina<>(usuarioDAO.buscar(filtro), filtro.getPagina(), filtro.getTamano(), usuarioDAO.contar(filtro));
    }

    public List<Usuario> paraReporte(Filtro filtro) {
        filtro.setPagina(1);
        filtro.setTamano(100);
        return usuarioDAO.buscar(filtro);
    }

    public Usuario obtener(int idUsuario) {
        return usuarioDAO.buscarPorId(idUsuario).orElseThrow(() -> new NegocioException("El usuario no existe."));
    }

    public Usuario crear(UsuarioForm form, int idAdmin, String ip) {
        if (!form.getUsername().matches("[a-z0-9._]{4,30}")) {
            throw new NegocioException("El usuario debe tener de 4 a 30 caracteres: letras, números, punto o guion bajo.");
        }
        if (usuarioDAO.existeUsername(form.getUsername())) {
            throw new NegocioException("El usuario " + form.getUsername() + " ya existe.");
        }
        Rol rol = rolDeTrabajador(form.getRol());
        validarClave(form.getPassword());
        Usuario u = new Usuario();
        u.setUsername(form.getUsername());
        u.setNombreCompleto(validarNombre(form.getNombreCompleto()));
        u.setRol(rol.getNombre());
        u.setActivo(form.isActivo());
        u.setPasswordHash(authService.encriptar(form.getPassword()));
        usuarioDAO.insertar(u);
        registro.registrar(idAdmin, "USUARIO_CREADO", USUARIO + u.getUsername() + " (" + u.getNombreCompleto()
                + ") creado con rol " + rol.getNombre(), RegistroActividad.AVISO, ip);
        return u;
    }

    public void actualizar(int idUsuario, UsuarioForm form, int idAdmin, String ip) {
        Usuario u = obtener(idUsuario);
        String nombre = validarNombre(form.getNombreCompleto());
        String rolNuevo = u.getRol();
        boolean esCliente = Roles.CLIENTE.equals(u.getRol());
        if (!esCliente) {
            rolNuevo = rolDeTrabajador(form.getRol()).getNombre();
        }
        if (idUsuario == idAdmin && (!rolNuevo.equals(u.getRol()) || !form.isActivo())) {
            throw new NegocioException("No puedes cambiar tu propio rol ni desactivar tu usuario.");
        }
        usuarioDAO.actualizarCuenta(idUsuario, nombre, rolNuevo, form.isActivo());
        StringBuilder detalle = new StringBuilder(USUARIO).append(u.getUsername()).append(" actualizado");
        if (!rolNuevo.equals(u.getRol())) detalle.append(". Rol ").append(u.getRol()).append(" → ").append(rolNuevo);
        if (form.isActivo() != u.isActivo()) detalle.append(form.isActivo() ? ". Reactivado" : ". Desactivado");
        registro.registrar(idAdmin, "USUARIO_EDITADO", detalle.toString(), RegistroActividad.AVISO, ip);
    }

    public void cambiarBloqueo(int idUsuario, boolean bloquear, int idAdmin, String ip) {
        Usuario u = obtener(idUsuario);
        if (idUsuario == idAdmin) {
            throw new NegocioException("No puedes bloquear tu propio usuario.");
        }
        usuarioDAO.cambiarBloqueo(idUsuario, bloquear);
        registro.registrar(idAdmin, bloquear ? "USUARIO_BLOQUEADO" : "USUARIO_DESBLOQUEADO",
                USUARIO + u.getUsername() + (bloquear ? " bloqueado" : " desbloqueado") + " por el administrador",
                bloquear ? RegistroActividad.ALERTA : RegistroActividad.AVISO, ip);
    }

    public void restablecerClave(int idUsuario, String nueva, String confirmacion, int idAdmin, String ip) {
        Usuario u = obtener(idUsuario);
        if (Roles.CLIENTE.equals(u.getRol())) {
            registro.registrar(idAdmin, "CLAVE_CLIENTE_DENEGADA", "Intento de cambiar la contraseña del cliente "
                    + u.getUsername() + " desde administración", RegistroActividad.ALERTA, ip);
            throw new NegocioException("La contraseña de un cliente solo la puede cambiar el propio cliente desde su perfil.");
        }
        if (idUsuario == idAdmin) {
            throw new NegocioException("Cambia tu propia contraseña desde Mi perfil, ingresando la actual.");
        }
        validarClave(nueva);
        if (!nueva.equals(confirmacion)) {
            throw new NegocioException("Las contraseñas no coinciden.");
        }
        usuarioDAO.actualizarPassword(idUsuario, authService.encriptar(nueva));
        registro.registrar(idAdmin, "CLAVE_RESTABLECIDA", "Contraseña de " + u.getUsername()
                + " restablecida por el administrador", RegistroActividad.AVISO, ip);
    }

    private Rol rolDeTrabajador(String nombre) {
        Rol rol = rolDAO.buscarPorNombre(nombre == null ? "" : nombre)
                .orElseThrow(() -> new NegocioException("Selecciona un rol válido."));
        if (rol.isEsCliente()) {
            throw new NegocioException("Los clientes se registran desde la web o en ventanilla, no desde aquí.");
        }
        if (!rol.isActivo()) {
            throw new NegocioException("El rol " + rol.getEtiqueta() + " está desactivado.");
        }
        return rol;
    }

    private String validarNombre(String nombre) {
        if (nombre == null || nombre.trim().length() < 3 || nombre.trim().length() > 100) {
            throw new NegocioException("Escribe el nombre completo (3 a 100 caracteres).");
        }
        return nombre.trim();
    }

    private void validarClave(String clave) {
        if (clave == null || clave.length() < 8 || clave.length() > 64
                || !clave.matches(".*[A-Za-z].*") || !clave.matches(".*\\d.*")) {
            throw new NegocioException("La contraseña debe tener entre 8 y 64 caracteres, con letras y números.");
        }
    }
}
