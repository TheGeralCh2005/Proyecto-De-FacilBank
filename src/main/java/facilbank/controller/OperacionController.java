package facilbank.controller;

import facilbank.model.Recibo;
import facilbank.service.CuentaService;
import facilbank.service.NegocioException;
import facilbank.service.NotificacionService;
import facilbank.service.OperacionService;
import facilbank.service.ReciboService;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cliente")
public class OperacionController {

    private final OperacionService operacionService;
    private final CuentaService cuentaService;
    private final NotificacionService notificacionService;
    private final ReciboService reciboService;

    public OperacionController(OperacionService operacionService, CuentaService cuentaService,
                               NotificacionService notificacionService, ReciboService reciboService) {
        this.operacionService = operacionService;
        this.cuentaService = cuentaService;
        this.notificacionService = notificacionService;
        this.reciboService = reciboService;
    }

    @ModelAttribute
    public void comunes(HttpSession session, Model model) {
        if (session.getAttribute(Sesion.ID_CLIENTE) != null) {
            model.addAttribute("sinLeer", notificacionService.contarNoLeidas(Sesion.idCliente(session)));
        }
    }

    @GetMapping("/transferencia")
    public String transferencia(HttpSession session, Model model) {
        model.addAttribute("cuentas", cuentaService.listarCuentas(Sesion.idCliente(session)));
        return "cliente_transferencia";
    }

    @PostMapping("/transferencia")
    public String transferir(@RequestParam String origen, @RequestParam String destino,
                             @RequestParam BigDecimal monto,
                             HttpSession session, RedirectAttributes ra) {
        try {
            operacionService.transferir(Sesion.idCliente(session), Sesion.idUsuario(session),
                    origen, destino, monto);
            ra.addFlashAttribute(Avisos.OK, "Transferencia realizada correctamente.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:/cliente/transferencia";
    }

    @GetMapping("/pagos")
    public String pagos(@RequestParam(required = false) String servicio,
                        @RequestParam(required = false) String codigo,
                        HttpSession session, Model model) {
        int idCliente = Sesion.idCliente(session);
        model.addAttribute("cuentas", cuentaService.listarCuentas(idCliente));
        model.addAttribute("servicios", OperacionService.SERVICIOS);
        model.addAttribute("empresas", ReciboService.EMPRESAS);
        model.addAttribute("frecuentes", reciboService.frecuentes(idCliente));
        model.addAttribute("servicioElegido", servicio == null ? OperacionService.SERVICIOS.get(0) : servicio);
        model.addAttribute("codigo", codigo);
        if (codigo != null && servicio != null) {
            try {
                List<Recibo> recibos = reciboService.consultar(servicio, codigo, idCliente);
                List<Recibo> pendientes = recibos.stream().filter(r -> !r.isPagado())
                        .sorted(Comparator.comparing(Recibo::getPeriodo)).toList();
                model.addAttribute("consultado", true);
                model.addAttribute("pendientes", pendientes);
                model.addAttribute("pagados", recibos.stream().filter(Recibo::isPagado).limit(3).toList());
                model.addAttribute("titular", recibos.get(0).getTitular());
                model.addAttribute("total", pendientes.stream().map(Recibo::getMonto)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            } catch (NegocioException e) {
                model.addAttribute(Avisos.ERROR, e.getMessage());
            }
        }
        return "cliente_pagos";
    }

    @PostMapping("/pagos/pagar")
    public String pagar(@RequestParam String servicio, @RequestParam String codigo,
                        @RequestParam(required = false) List<Integer> recibos, @RequestParam String origen,
                        HttpSession session, RedirectAttributes ra) {
        try {
            BigDecimal total = reciboService.pagar(Sesion.idCliente(session), Sesion.idUsuario(session),
                    servicio, codigo, recibos, origen);
            ra.addFlashAttribute(Avisos.OK, "Pago realizado: S/ " + String.format(Locale.US, "%,.2f", total)
                    + " a " + ReciboService.EMPRESAS.get(servicio) + ". Revisa el comprobante en tus movimientos.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        ra.addAttribute("servicio", servicio);
        ra.addAttribute("codigo", codigo);
        return "redirect:/cliente/pagos";
    }
}
