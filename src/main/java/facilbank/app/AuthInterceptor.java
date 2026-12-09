package facilbank.app;

import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Usuario;
import facilbank.service.PermisoService;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import org.springframework.web.servlet.HandlerInterceptor;

public class AuthInterceptor implements HandlerInterceptor {

    private final PermisoService permisoService;
    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();

    public AuthInterceptor(PermisoService permisoService) {
        this.permisoService = permisoService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String contexto = request.getContextPath();
        HttpSession session = request.getSession(false);
        String rol = session == null ? null : (String) session.getAttribute(Sesion.ROL);
        if (rol == null) {
            response.sendRedirect(contexto + "/login?expirada");
            return false;
        }
        if (!sesionVigente(session)) {
            session.invalidate();
            response.sendRedirect(contexto + "/login?revocada");
            return false;
        }
        String ruta = request.getRequestURI().substring(contexto.length());
        if (permisoService.esRutaProtegida(ruta) && !autorizado(session, rol, ruta)) {
            response.sendRedirect(contexto + "/sin-permiso");
            return false;
        }
        request.setAttribute("permisos", permisoService.codigosDe(rol));
        session.setAttribute(Sesion.INICIO, permisoService.inicioDe(rol).orElse("/perfil"));
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "same-origin");
        return true;
    }

    private boolean autorizado(HttpSession session, String rol, String ruta) {
        boolean zonaCliente = ruta.startsWith("/cliente") || ruta.startsWith("/reportes/cliente");
        if (zonaCliente && session.getAttribute(Sesion.ID_CLIENTE) == null) {
            return false;
        }
        return permisoService.puedeAcceder(rol, ruta);
    }

    private boolean sesionVigente(HttpSession session) {
        Object id = session.getAttribute(Sesion.ID_USUARIO);
        if (!(id instanceof Integer)) return false;
        Optional<Usuario> usuario = usuarioDAO.buscarPorId((Integer) id);
        if (usuario.isEmpty()) return false;
        Usuario u = usuario.get();
        return u.isActivo() && !u.isBloqueado() && u.getRol().equals(session.getAttribute(Sesion.ROL));
    }
}
