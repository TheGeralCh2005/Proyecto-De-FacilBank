package facilbank.controller;

import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.model.Solicitud;
import facilbank.service.CajeroService;
import facilbank.service.NegocioException;
import facilbank.service.RegistroActividad;
import facilbank.service.SolicitudService;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

public abstract class GestionSolicitudes {

    private final SolicitudService solicitudService;
    private final RegistroActividad registro;
    private final String base;

    protected GestionSolicitudes(SolicitudService solicitudService, RegistroActividad registro, String base) {
        this.solicitudService = solicitudService;
        this.registro = registro;
        this.base = base;
    }

    @GetMapping
    public String lista(@ModelAttribute("filtro") Filtro filtro, HttpServletRequest request, Model model) {
        if (filtro.getTipo() == null && request.getParameter("tipo") == null) {
            filtro.setTipo(Solicitud.PENDIENTE);
        }
        model.addAttribute("pagina", solicitudService.buscar(filtro));
        model.addAttribute("estados", SolicitudService.ESTADOS);
        model.addAttribute("conteo", solicitudService.conteoPorEstado());
        model.addAttribute("base", base);
        return "solicitudes_lista";
    }

    @GetMapping("/{idSolicitud}")
    public String detalle(@PathVariable int idSolicitud, Model model, RedirectAttributes ra) {
        try {
            Solicitud solicitud = solicitudService.obtener(idSolicitud);
            model.addAttribute("solicitud", solicitud);
            model.addAttribute("tipos", CajeroService.TIPOS_CUENTA);
            model.addAttribute("numeroSugerido", solicitudService.siguienteNumeroCuenta());
            model.addAttribute("reniecConfigurado", solicitudService.reniecConfigurado());
            model.addAttribute("base", base);
            return "solicitud_detalle";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:" + base;
        }
    }

    @PostMapping("/{idSolicitud}/reniec")
    public String verificarReniec(@PathVariable int idSolicitud, HttpSession session, HttpServletRequest request,
                                  RedirectAttributes ra) {
        try {
            Solicitud s = solicitudService.verificarReniec(idSolicitud, Sesion.idUsuario(session), registro.ip(request));
            if (s.isIdentidadConfirmada()) {
                ra.addFlashAttribute(Avisos.OK, "Identidad confirmada: los datos coinciden con RENIEC.");
            } else {
                ra.addFlashAttribute(Avisos.ERROR, "Los datos registrados no coinciden con RENIEC. Revisa y rechaza la solicitud.");
            }
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:" + base + "/" + idSolicitud;
    }

    @PostMapping("/{idSolicitud}/aprobar")
    public String aprobar(@PathVariable int idSolicitud, @RequestParam(required = false) String observacion,
                          HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            solicitudService.aprobar(idSolicitud, Sesion.idUsuario(session), observacion, registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Solicitud aprobada. Ahora crea y activa la cuenta del cliente.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:" + base + "/" + idSolicitud;
    }

    @PostMapping("/{idSolicitud}/rechazar")
    public String rechazar(@PathVariable int idSolicitud, @RequestParam String motivo,
                           HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            solicitudService.rechazar(idSolicitud, Sesion.idUsuario(session), motivo, registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Solicitud rechazada. El cliente verá el motivo al consultar su estado.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:" + base + "/" + idSolicitud;
    }

    @PostMapping("/{idSolicitud}/activar")
    public String activar(@PathVariable int idSolicitud, @RequestParam String tipoCuenta,
                          @RequestParam(required = false) BigDecimal deposito,
                          HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            Cuenta cuenta = solicitudService.activar(idSolicitud, Sesion.idUsuario(session), tipoCuenta, deposito,
                    registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Cuenta " + cuenta.getNumeroCuenta()
                    + " creada y activada. El cliente ya puede ingresar con su usuario.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:" + base + "/" + idSolicitud;
    }
}
