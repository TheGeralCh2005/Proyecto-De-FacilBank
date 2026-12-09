package facilbank.controller;

import facilbank.model.Credito;
import facilbank.model.Estados;
import facilbank.model.Filtro;
import facilbank.patterns.facade.EvaluacionCreditoFacade;
import facilbank.service.AsesorService;
import facilbank.service.NegocioException;
import facilbank.service.RegistroActividad;
import facilbank.util.Json;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Locale;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/asesor")
public class AsesorController {

    private static final String VOLVER_SOLICITUD = "redirect:/asesor/solicitud/";

    private final AsesorService asesorService;
    private final EvaluacionCreditoFacade evaluacion;
    private final RegistroActividad registro;

    public AsesorController(AsesorService asesorService, EvaluacionCreditoFacade evaluacion,
                            RegistroActividad registro) {
        this.asesorService = asesorService;
        this.evaluacion = evaluacion;
        this.registro = registro;
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        model.addAttribute("pendientes", asesorService.contarPorEstado(Estados.SOLICITADO)
                + asesorService.contarPorEstado(Estados.EN_EVALUACION));
        model.addAttribute("enEvaluacion", asesorService.contarPorEstado(Estados.EN_EVALUACION));
        model.addAttribute("aprobados", asesorService.contarPorEstado(Estados.APROBADO));
        model.addAttribute("rechazados", asesorService.contarPorEstado(Estados.RECHAZADO));
        model.addAttribute("montoAprobado", asesorService.montoPorEstado(Estados.APROBADO));
        model.addAttribute("montoPendiente", asesorService.montoPorEstado(Estados.SOLICITADO)
                .add(asesorService.montoPorEstado(Estados.EN_EVALUACION)));
        model.addAttribute("tasaAprobacion", asesorService.tasaAprobacion());
        model.addAttribute("distribucion", Json.valores(asesorService.distribucionPorEstado()));
        List<Credito> pendientes = asesorService.listarPendientes();
        model.addAttribute("ultimas", pendientes.size() > 5 ? pendientes.subList(0, 5) : pendientes);
        return "asesor_panel";
    }

    @GetMapping("/solicitudes")
    public String solicitudes(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", asesorService.paginar(asesorService.listarPendientes(), filtro));
        model.addAttribute("estados", List.of(Estados.SOLICITADO, Estados.EN_EVALUACION));
        return "asesor_solicitudes";
    }

    @GetMapping("/resueltas")
    public String resueltas(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", asesorService.paginar(asesorService.listarResueltas(), filtro));
        model.addAttribute("estados", List.of(Estados.APROBADO, Estados.RECHAZADO));
        return "asesor_resueltas";
    }

    @GetMapping("/cliente/{idCliente}")
    public String historial(@PathVariable int idCliente, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("historial", asesorService.historial(idCliente));
            return "asesor_cliente";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/asesor/solicitudes";
        }
    }

    @GetMapping("/solicitud/{idCredito}")
    public String detalle(@PathVariable int idCredito, Model model, RedirectAttributes ra) {
        try {
            Credito credito = asesorService.obtenerCredito(idCredito);
            model.addAttribute("credito", credito);
            model.addAttribute("historial", asesorService.historial(credito.getIdCliente()));
            model.addAttribute("cuentasAbono", evaluacion.cuentasParaAbono(credito.getIdCliente()));
            return "asesor_evaluacion";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/asesor/solicitudes";
        }
    }

    @PostMapping("/solicitud/{idCredito}/evaluar")
    public String iniciarEvaluacion(@PathVariable int idCredito,
                                    @RequestParam(required = false) String observaciones,
                                    HttpSession session, RedirectAttributes ra) {
        try {
            evaluacion.iniciarEvaluacion(idCredito, Sesion.idUsuario(session), observaciones);
            ra.addFlashAttribute(Avisos.OK, "La solicitud pasó a evaluación y el cliente fue avisado.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return VOLVER_SOLICITUD + idCredito;
    }

    @PostMapping("/solicitud/{idCredito}/observaciones")
    public String guardarObservaciones(@PathVariable int idCredito, @RequestParam String observaciones,
                                       HttpSession session, RedirectAttributes ra) {
        try {
            evaluacion.registrarObservaciones(idCredito, Sesion.idUsuario(session), observaciones);
            ra.addFlashAttribute(Avisos.OK, "Observaciones guardadas.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return VOLVER_SOLICITUD + idCredito;
    }

    @PostMapping("/solicitud/{idCredito}/aprobar")
    public String aprobar(@PathVariable int idCredito,
                          @RequestParam(required = false) String observaciones,
                          @RequestParam(required = false) Integer idCuenta,
                          HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            Credito credito = evaluacion.aprobar(idCredito, Sesion.idUsuario(session), observaciones, idCuenta);
            registrarDesembolso(credito, session, request);
            ra.addFlashAttribute(Avisos.OK, "Crédito aprobado y S/ " + monto(credito) + " abonados en la cuenta "
                    + credito.getCuentaDesembolso() + ". El cliente fue notificado.");
            return "redirect:/asesor/credito/" + idCredito + "/cronograma";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return VOLVER_SOLICITUD + idCredito;
        }
    }

    @PostMapping("/credito/{idCredito}/desembolsar")
    public String desembolsar(@PathVariable int idCredito, @RequestParam(required = false) Integer idCuenta,
                              HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            Credito credito = evaluacion.desembolsar(idCredito, Sesion.idUsuario(session), idCuenta);
            registrarDesembolso(credito, session, request);
            ra.addFlashAttribute(Avisos.OK, "Se abonaron S/ " + monto(credito) + " en la cuenta "
                    + credito.getCuentaDesembolso() + ".");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return VOLVER_SOLICITUD + idCredito;
    }

    private void registrarDesembolso(Credito credito, HttpSession session, HttpServletRequest request) {
        registro.registrar(Sesion.idUsuario(session), "DESEMBOLSO_CREDITO", "Crédito N° " + credito.getIdCredito()
                + " de " + credito.getClienteNombre() + ": S/ " + monto(credito) + " abonados en la cuenta "
                + credito.getCuentaDesembolso(), RegistroActividad.INFO, registro.ip(request));
    }

    private static String monto(Credito credito) {
        return String.format(Locale.US, "%,.2f", credito.getMonto());
    }

    @PostMapping("/solicitud/{idCredito}/rechazar")
    public String rechazar(@PathVariable int idCredito,
                           @RequestParam(required = false) String observaciones,
                           HttpSession session, RedirectAttributes ra) {
        try {
            evaluacion.rechazar(idCredito, Sesion.idUsuario(session), observaciones);
            ra.addFlashAttribute(Avisos.OK, "Solicitud rechazada. El cliente fue notificado.");
            return "redirect:/asesor/resueltas";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return VOLVER_SOLICITUD + idCredito;
        }
    }

    @GetMapping("/credito/{idCredito}/cronograma")
    public String cronograma(@PathVariable int idCredito, Model model, RedirectAttributes ra) {
        try {
            Credito credito = asesorService.obtenerCredito(idCredito);
            model.addAttribute("credito", credito);
            model.addAttribute("cuotas", asesorService.cronograma(credito));
            return "asesor_cronograma";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/asesor/resueltas";
        }
    }
}
