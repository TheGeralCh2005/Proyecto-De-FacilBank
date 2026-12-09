package facilbank.controller;

import facilbank.service.NegocioException;
import facilbank.service.PerfilService;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/perfil")
public class PerfilController {

    private static final String VOLVER_PERFIL = "redirect:/perfil";

    private final PerfilService perfilService;

    public PerfilController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping
    public String perfil(HttpSession session, Model model) {
        model.addAttribute("usuario", perfilService.obtener(Sesion.idUsuario(session)));
        Object idCliente = session.getAttribute(Sesion.ID_CLIENTE);
        if (idCliente != null) {
            model.addAttribute("cliente", perfilService.cliente((Integer) idCliente));
        }
        return "perfil";
    }

    @PostMapping("/foto")
    public String foto(@RequestParam("archivo") MultipartFile archivo,
                       HttpSession session, RedirectAttributes ra) {
        try {
            String nombre = perfilService.guardarFoto(Sesion.idUsuario(session), archivo);
            session.setAttribute(Sesion.FOTO, nombre);
            ra.addFlashAttribute(Avisos.OK, "Foto de perfil actualizada.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return VOLVER_PERFIL;
    }

    @PostMapping("/foto/quitar")
    public String quitarFoto(HttpSession session, RedirectAttributes ra) {
        perfilService.quitarFoto(Sesion.idUsuario(session));
        session.setAttribute(Sesion.FOTO, null);
        ra.addFlashAttribute(Avisos.OK, "Foto de perfil eliminada.");
        return VOLVER_PERFIL;
    }

    @PostMapping("/datos")
    public String datos(@RequestParam String nombreCompleto, HttpSession session, RedirectAttributes ra) {
        if (session.getAttribute(Sesion.ID_CLIENTE) != null) {
            ra.addFlashAttribute(Avisos.ERROR, "Tus nombres y apellidos solo se corrigen en una agencia con tu DNI.");
            return VOLVER_PERFIL;
        }
        try {
            String nombre = perfilService.actualizarNombre(Sesion.idUsuario(session), nombreCompleto);
            session.setAttribute(Sesion.USUARIO, nombre);
            ra.addFlashAttribute(Avisos.OK, "Datos actualizados.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return VOLVER_PERFIL;
    }

    @PostMapping("/contacto")
    public String contacto(@RequestParam String email, @RequestParam String telefono,
                           @RequestParam(required = false) String direccion,
                           HttpSession session, RedirectAttributes ra) {
        try {
            perfilService.actualizarContacto(Sesion.idUsuario(session), Sesion.idCliente(session),
                    email, telefono, direccion);
            ra.addFlashAttribute(Avisos.OK, "Datos de contacto actualizados.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return VOLVER_PERFIL;
    }

    @PostMapping("/password")
    public String password(@RequestParam String actual, @RequestParam String nueva,
                           @RequestParam String confirmacion, HttpSession session, RedirectAttributes ra) {
        try {
            perfilService.cambiarPassword(Sesion.idUsuario(session), actual, nueva, confirmacion);
            ra.addFlashAttribute(Avisos.OK, "Contraseña actualizada.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return VOLVER_PERFIL;
    }
}
