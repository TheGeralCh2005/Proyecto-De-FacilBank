package facilbank.controller;

import facilbank.model.RegistroCliente;
import facilbank.model.Solicitud;
import facilbank.service.CajeroService;
import facilbank.service.NegocioException;
import facilbank.service.RegistroActividad;
import facilbank.service.SolicitudService;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RegistroController {

    private static final int MAX_CONSULTAS_FALLIDAS = 5;
    private static final String VISTA_CONSULTA = "solicitud_consulta";

    private final SolicitudService solicitudService;
    private final RegistroActividad registro;

    public RegistroController(SolicitudService solicitudService, RegistroActividad registro) {
        this.solicitudService = solicitudService;
        this.registro = registro;
    }

    @GetMapping("/registro")
    public String formulario(HttpSession session, Model model) {
        if (Sesion.rolActual(session) != null) {
            return "redirect:/login";
        }
        if (!model.containsAttribute("datos")) {
            model.addAttribute("datos", new RegistroCliente());
        }
        model.addAttribute("tipos", CajeroService.TIPOS_CUENTA);
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@ModelAttribute("datos") RegistroCliente datos, HttpServletRequest request,
                            Model model) {
        try {
            Solicitud solicitud = solicitudService.registrar(datos, registro.ip(request));
            HttpSession anterior = request.getSession(false);
            if (anterior != null) {
                anterior.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setAttribute(Sesion.SOLICITUD, solicitud.getCodigo());
            return "redirect:/solicitud/estado?nueva";
        } catch (NegocioException e) {
            datos.setPassword(null);
            datos.setConfirmacion(null);
            model.addAttribute(Avisos.ERROR, e.getMessage());
            model.addAttribute("tipos", CajeroService.TIPOS_CUENTA);
            return "registro";
        }
    }

    @GetMapping("/solicitud/estado")
    public String estado(HttpSession session, HttpServletRequest request, Model model) {
        Object codigo = session.getAttribute(Sesion.SOLICITUD);
        if (codigo == null) {
            return "redirect:/solicitud/consulta";
        }
        model.addAttribute("solicitud", solicitudService.obtenerPorCodigo(codigo.toString()));
        model.addAttribute("nueva", request.getParameter("nueva") != null);
        return "solicitud_estado";
    }

    @GetMapping("/solicitud/consulta")
    public String consulta() {
        return VISTA_CONSULTA;
    }

    @PostMapping("/solicitud/consulta")
    public String consultar(@RequestParam String codigo, @RequestParam String dni, HttpSession session,
                            HttpServletRequest request, Model model) {
        int fallidas = session.getAttribute(Sesion.CONSULTAS_FALLIDAS) instanceof Integer n ? n : 0;
        if (fallidas >= MAX_CONSULTAS_FALLIDAS) {
            model.addAttribute(Avisos.ERROR, "Hiciste demasiados intentos. Cierra el navegador e inténtalo más tarde.");
            return VISTA_CONSULTA;
        }
        try {
            Solicitud s = solicitudService.consultar(codigo, dni);
            session.removeAttribute(Sesion.CONSULTAS_FALLIDAS);
            session.setAttribute(Sesion.SOLICITUD, s.getCodigo());
            return "redirect:/solicitud/estado";
        } catch (NegocioException e) {
            session.setAttribute(Sesion.CONSULTAS_FALLIDAS, fallidas + 1);
            if (fallidas + 1 >= MAX_CONSULTAS_FALLIDAS) {
                registro.registrar(null, "CONSULTA_SOLICITUD_BLOQUEADA",
                        "Demasiadas consultas fallidas de solicitud", RegistroActividad.ALERTA, registro.ip(request));
            }
            model.addAttribute(Avisos.ERROR, e.getMessage());
            model.addAttribute("codigo", codigo);
            return VISTA_CONSULTA;
        }
    }

    @PostMapping("/solicitud/salir")
    public String salir(HttpSession session, RedirectAttributes ra) {
        session.removeAttribute(Sesion.SOLICITUD);
        ra.addFlashAttribute(Avisos.OK, "Cerraste la consulta de tu solicitud.");
        return "redirect:/login";
    }
}
