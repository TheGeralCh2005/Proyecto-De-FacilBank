package facilbank.controller;

import facilbank.service.AuthService;
import facilbank.service.NegocioException;
import facilbank.service.PermisoService;
import facilbank.service.RegistroActividad;
import facilbank.service.SolicitudPendienteException;
import facilbank.service.UsuarioAutenticado;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    private final AuthService authService;
    private final RegistroActividad registro;
    private final PermisoService permisoService;

    public LoginController(AuthService authService, RegistroActividad registro, PermisoService permisoService) {
        this.authService = authService;
        this.registro = registro;
        this.permisoService = permisoService;
    }

    @GetMapping("/")
    public String raiz() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String mostrarLogin(HttpSession session, HttpServletRequest request, Model model) {
        String rol = Sesion.rolActual(session);
        if (rol != null) {
            return "redirect:" + destino(rol);
        }
        if (request.getParameter("expirada") != null) {
            model.addAttribute(Avisos.ERROR, "Tu sesión terminó. Ingresa de nuevo.");
        }
        if (request.getParameter("revocada") != null) {
            model.addAttribute(Avisos.ERROR, "Tu acceso cambió o fue suspendido. Ingresa de nuevo o comunícate con el banco.");
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password,
                        HttpServletRequest request, Model model) {
        try {
            UsuarioAutenticado u = authService.iniciarSesion(username, password, registro.ip(request));
            HttpSession session = renovarSesion(request);
            session.setAttribute(Sesion.ID_USUARIO, u.getIdUsuario());
            session.setAttribute(Sesion.ROL, u.getRol());
            session.setAttribute(Sesion.ROL_ETIQUETA, u.getRolEtiqueta());
            session.setAttribute(Sesion.USUARIO, u.getNombre());
            session.setAttribute(Sesion.INICIALES, u.getIniciales());
            session.setAttribute(Sesion.FOTO, u.getFoto());
            if (u.getIdCliente() != null) {
                session.setAttribute(Sesion.ID_CLIENTE, u.getIdCliente());
            }
            String inicio = destino(u.getRol());
            session.setAttribute(Sesion.INICIO, inicio);
            return "redirect:" + inicio;
        } catch (SolicitudPendienteException e) {
            HttpSession session = renovarSesion(request);
            session.setAttribute(Sesion.SOLICITUD, e.getCodigo());
            return "redirect:/solicitud/estado";
        } catch (NegocioException e) {
            model.addAttribute(Avisos.ERROR, e.getMessage());
            model.addAttribute("username", username);
            return "login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session, HttpServletRequest request) {
        Object idUsuario = session.getAttribute(Sesion.ID_USUARIO);
        if (idUsuario != null) {
            registro.registrar((Integer) idUsuario, "LOGOUT", "Cierre de sesión",
                    RegistroActividad.INFO, registro.ip(request));
        }
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/sin-permiso")
    public String sinPermiso(HttpSession session, Model model) {
        String rol = Sesion.rolActual(session);
        model.addAttribute("inicio", rol == null ? "/login" : destino(rol));
        return "sin_permiso";
    }

    private HttpSession renovarSesion(HttpServletRequest request) {
        HttpSession anterior = request.getSession(false);
        if (anterior != null) {
            anterior.invalidate();
        }
        return request.getSession(true);
    }

    private String destino(String rol) {
        return permisoService.inicioDe(rol).orElse("/perfil");
    }
}
