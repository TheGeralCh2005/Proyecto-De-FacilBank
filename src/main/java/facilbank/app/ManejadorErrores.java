package facilbank.app;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import facilbank.service.NegocioException;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class ManejadorErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(NegocioException.class)
    public String negocio(NegocioException e, HttpServletRequest request, Model model, RedirectAttributes ra) {
        String inicio = inicio(request);
        if (request.getRequestURI().equals(inicio)) {
            model.addAttribute("mensaje", e.getMessage());
            model.addAttribute("inicio", "/login");
            return "error_general";
        }
        ra.addFlashAttribute("error", e.getMessage());
        return "redirect:" + inicio;
    }

    @ExceptionHandler(Exception.class)
    public String general(Exception e, HttpServletRequest request, Model model) {
        LOG.warn("Error no controlado en {}", request.getRequestURI(), e);
        model.addAttribute("mensaje", "Ocurrió un problema al procesar la solicitud. Intenta de nuevo.");
        model.addAttribute("inicio", inicio(request));
        return "error_general";
    }

    private String inicio(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(Sesion.ROL) == null) return "/login";
        Object inicio = session.getAttribute(Sesion.INICIO);
        return inicio == null ? "/perfil" : inicio.toString();
    }
}
