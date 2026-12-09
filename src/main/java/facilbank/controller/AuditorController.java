package facilbank.controller;

import facilbank.model.Filtro;
import facilbank.service.AuditoriaService;
import facilbank.util.Json;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/auditor")
public class AuditorController {

    private final AuditoriaService auditoriaService;

    public AuditorController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        model.addAttribute("registrosHoy", auditoriaService.registrosDelDia());
        model.addAttribute("operacionesHoy", auditoriaService.operacionesDelDia());
        model.addAttribute("cuentasActivas", auditoriaService.cuentasActivas());
        model.addAttribute("totalClientes", auditoriaService.totalClientes());
        model.addAttribute("saldoBanco", auditoriaService.saldoTotalBanco());
        model.addAttribute("creditosAprobados", auditoriaService.creditosPorEstado("APROBADO"));
        model.addAttribute("serie", Json.serie(auditoriaService.movimientosPorMes()));
        model.addAttribute("niveles", Json.valores(auditoriaService.conteoPorNivel()));
        model.addAttribute("tipos", Json.valores(auditoriaService.totalesPorTipo()));
        model.addAttribute("actividad", auditoriaService.actividadReciente(8));
        Filtro filtro = new Filtro();
        filtro.setTamano(100);
        model.addAttribute("alertas", auditoriaService.evaluarRiesgos(filtro));
        return "auditor_panel";
    }

    @GetMapping("/bitacora")
    public String bitacora(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", auditoriaService.buscarBitacora(filtro));
        model.addAttribute("nivelesDisponibles", List.of("INFO", "AVISO", "ALERTA"));
        return "auditor_bitacora";
    }

    @GetMapping("/transacciones")
    public String transacciones(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", auditoriaService.buscarTransacciones(filtro));
        model.addAttribute("tiposDisponibles",
                List.of("DEPOSITO", "RETIRO", "TRANSFERENCIA", "PAGO_SERVICIO"));
        return "auditor_transacciones";
    }

    @GetMapping("/riesgos")
    public String riesgos(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("alertas", auditoriaService.evaluarRiesgos(filtro));
        model.addAttribute("reglas", auditoriaService.nombresDeReglas());
        return "auditor_riesgos";
    }
}
