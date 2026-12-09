package facilbank.controller;

import facilbank.model.Credito;
import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.service.CreditoService;
import facilbank.service.CuentaService;
import facilbank.service.NegocioException;
import facilbank.service.NotificacionService;
import facilbank.util.Json;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cliente")
public class ClienteController {

    private final CuentaService cuentaService;
    private final CreditoService creditoService;
    private final NotificacionService notificacionService;

    public ClienteController(CuentaService cuentaService, CreditoService creditoService,
                             NotificacionService notificacionService) {
        this.cuentaService = cuentaService;
        this.creditoService = creditoService;
        this.notificacionService = notificacionService;
    }

    @ModelAttribute
    public void comunes(HttpSession session, Model model) {
        if (session.getAttribute(Sesion.ID_CLIENTE) != null) {
            model.addAttribute("sinLeer", notificacionService.contarNoLeidas(Sesion.idCliente(session)));
        }
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        int id = Sesion.idCliente(session);
        List<Cuenta> cuentas = cuentaService.listarCuentas(id);
        model.addAttribute("cuentas", cuentas);
        model.addAttribute("saldoTotal", cuentaService.sumarSaldos(cuentas));
        model.addAttribute("notificaciones", notificacionService.listarNoLeidas(id));
        model.addAttribute("ultimos", cuentaService.ultimosMovimientos(id, 5));
        model.addAttribute("serie", Json.serie(cuentaService.serieMensual(id)));
        model.addAttribute("distribucion", Json.valores(cuentaService.distribucionPorTipo(id)));
        model.addAttribute("creditos", creditoService.listar(id));
        return "cliente_dashboard";
    }

    @PostMapping("/notificaciones/leer")
    public String leerNotificaciones(HttpSession session) {
        notificacionService.marcarLeidas(Sesion.idCliente(session));
        return "redirect:/cliente/notificaciones";
    }

    @GetMapping("/notificaciones")
    public String notificaciones(HttpSession session, Model model) {
        model.addAttribute("notificaciones", notificacionService.listarTodas(Sesion.idCliente(session)));
        return "cliente_notificaciones";
    }

    @GetMapping("/movimientos")
    public String movimientos(@ModelAttribute("filtro") Filtro filtro, HttpSession session, Model model) {
        int id = Sesion.idCliente(session);
        model.addAttribute("cuentas", cuentaService.listarCuentas(id));
        try {
            model.addAttribute("pagina", cuentaService.buscarMovimientos(id, filtro));
        } catch (NegocioException e) {
            model.addAttribute(Avisos.ERROR, e.getMessage());
            filtro.setCuenta(null);
            model.addAttribute("pagina", cuentaService.buscarMovimientos(id, filtro));
        }
        return "cliente_movimientos";
    }

    @GetMapping("/credito")
    public String credito(HttpSession session, Model model) {
        model.addAttribute("creditos", creditoService.listar(Sesion.idCliente(session)));
        model.addAttribute("plazos", CreditoService.PLAZOS);
        model.addAttribute("tasa", CreditoService.TASA_REFERENCIAL);
        model.addAttribute("cuentas", creditoService.cuentasParaAbono(Sesion.idCliente(session)));
        return "cliente_credito";
    }

    @PostMapping("/credito")
    public String solicitarCredito(@RequestParam BigDecimal monto, @RequestParam int plazo,
                                   @RequestParam(required = false) Integer idCuenta,
                                   HttpSession session, RedirectAttributes ra) {
        try {
            creditoService.solicitar(Sesion.idCliente(session), Sesion.idUsuario(session), monto, plazo, idCuenta);
            ra.addFlashAttribute(Avisos.OK, "Solicitud enviada. Un asesor la revisará y te avisaremos aquí.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:/cliente/credito";
    }

    @GetMapping("/credito/{idCredito}")
    public String detalleCredito(@PathVariable int idCredito, HttpSession session,
                                 Model model, RedirectAttributes ra) {
        try {
            Credito credito = creditoService.obtenerDelCliente(Sesion.idCliente(session), idCredito);
            model.addAttribute("credito", credito);
            model.addAttribute("cuotas", "APROBADO".equals(credito.getEstado())
                    ? credito.generarCronograma() : List.of());
            return "cliente_credito_detalle";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/cliente/credito";
        }
    }
}
