package facilbank.controller;

import facilbank.model.AltaCliente;
import facilbank.model.Cliente;
import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.model.Movimiento;
import facilbank.model.PersonaReniec;
import facilbank.model.Solicitud;
import facilbank.patterns.facade.OperacionCajaFacade;
import facilbank.service.CajeroService;
import facilbank.service.NegocioException;
import facilbank.service.RegistroActividad;
import facilbank.service.ReniecService;
import facilbank.service.SolicitudService;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cajero")
public class CajeroController {

    private final CajeroService cajeroService;
    private final OperacionCajaFacade caja;
    private final SolicitudService solicitudService;
    private final ReniecService reniecService;
    private final RegistroActividad registro;

    public CajeroController(CajeroService cajeroService, OperacionCajaFacade caja, SolicitudService solicitudService,
                           ReniecService reniecService, RegistroActividad registro) {
        this.cajeroService = cajeroService;
        this.caja = caja;
        this.solicitudService = solicitudService;
        this.reniecService = reniecService;
        this.registro = registro;
    }

    @GetMapping("/panel")
    public String panel(HttpSession session, Model model) {
        int idCajero = Sesion.idUsuario(session);
        model.addAttribute("depositos", cajeroService.depositosDelDia(idCajero));
        model.addAttribute("retiros", cajeroService.retirosDelDia(idCajero));
        model.addAttribute("operaciones", cajeroService.operacionesContadasDelDia(idCajero));
        model.addAttribute("totalClientes", cajeroService.totalClientes());
        model.addAttribute("pendientes", solicitudService.contarPendientes());
        model.addAttribute("porActivar", solicitudService.contarPorEstado(Solicitud.APROBADA));
        model.addAttribute("movimientos", cajeroService.operacionesDelDia(idCajero));
        model.addAttribute("saldoCaja",
                cajeroService.depositosDelDia(idCajero).subtract(cajeroService.retirosDelDia(idCajero)));
        return "cajero_panel";
    }

    @GetMapping("/deposito")
    public String deposito(@RequestParam(required = false) String cuenta, Model model) {
        model.addAttribute("operacion", "deposito");
        cargarCuenta(cuenta, model);
        return "cajero_operacion";
    }

    @PostMapping("/deposito")
    public String registrarDeposito(@RequestParam String cuenta, @RequestParam BigDecimal monto,
                                    @RequestParam(required = false) String concepto,
                                    HttpSession session, RedirectAttributes ra) {
        try {
            Movimiento m = caja.depositar(Sesion.idUsuario(session), cuenta, monto, concepto);
            ra.addFlashAttribute(Avisos.OK, "Depósito registrado. Comprobante " + m.getNumeroComprobante() + ".");
            return "redirect:/cajero/comprobante/" + m.getIdMovimiento();
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/cajero/deposito?cuenta=" + cuenta;
        }
    }

    @GetMapping("/retiro")
    public String retiro(@RequestParam(required = false) String cuenta, Model model) {
        model.addAttribute("operacion", "retiro");
        cargarCuenta(cuenta, model);
        return "cajero_operacion";
    }

    @PostMapping("/retiro")
    public String registrarRetiro(@RequestParam String cuenta, @RequestParam BigDecimal monto,
                                  @RequestParam(required = false) String concepto,
                                  HttpSession session, RedirectAttributes ra) {
        try {
            Movimiento m = caja.retirar(Sesion.idUsuario(session), cuenta, monto, concepto);
            ra.addFlashAttribute(Avisos.OK, "Retiro registrado. Comprobante " + m.getNumeroComprobante() + ".");
            return "redirect:/cajero/comprobante/" + m.getIdMovimiento();
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/cajero/retiro?cuenta=" + cuenta;
        }
    }

    @GetMapping("/comprobante/{idMovimiento}")
    public String comprobante(@PathVariable int idMovimiento, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("movimiento", cajeroService.comprobante(idMovimiento));
            return "cajero_comprobante";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/cajero/panel";
        }
    }

    @GetMapping("/clientes")
    public String clientes(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", cajeroService.buscarClientes(filtro));
        return "cajero_clientes";
    }

    @GetMapping("/clientes/nuevo")
    public String nuevoCliente(Model model) {
        model.addAttribute("tipos", CajeroService.TIPOS_CUENTA);
        model.addAttribute("reniecConfigurado", reniecService.isConfigurado());
        return "cajero_nuevo_cliente";
    }

    @GetMapping("/clientes/reniec")
    public ResponseEntity<Map<String, Object>> consultarReniec(@RequestParam String dni, HttpSession session,
                                                               HttpServletRequest request) {
        Map<String, Object> respuesta = new LinkedHashMap<>();
        try {
            PersonaReniec persona = reniecService.consultar(dni);
            respuesta.put("ok", true);
            respuesta.put("nombres", persona.getNombres());
            respuesta.put("apellidos", persona.getApellidos());
            registro.registrar(Sesion.idUsuario(session), "RENIEC_CONSULTA",
                    "Consulta de DNI " + persona.getDni() + " para registro en ventanilla",
                    RegistroActividad.INFO, registro.ip(request));
        } catch (NegocioException e) {
            respuesta.put("ok", false);
            respuesta.put("mensaje", e.getMessage());
        }
        return ResponseEntity.ok(respuesta);
    }

    @PostMapping("/clientes/nuevo")
    public String registrarCliente(@ModelAttribute AltaCliente alta, HttpSession session, RedirectAttributes ra) {
        try {
            Cliente cliente = cajeroService.registrarCliente(Sesion.idUsuario(session), alta);
            ra.addFlashAttribute(Avisos.OK, "Cliente registrado. Usuario de acceso: " + cliente.getUsername()
                    + " · contraseña inicial: su número de DNI.");
            return "redirect:/cajero/clientes";
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/cajero/clientes/nuevo";
        }
    }

    @PostMapping("/clientes/{idCliente}/cuenta")
    public String abrirCuenta(@PathVariable int idCliente, @RequestParam String tipoCuenta,
                              HttpSession session, RedirectAttributes ra) {
        try {
            Cuenta cuenta = cajeroService.abrirCuenta(Sesion.idUsuario(session), idCliente, tipoCuenta);
            ra.addFlashAttribute(Avisos.OK, "Cuenta " + cuenta.getNumeroCuenta() + " abierta correctamente.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:/cajero/clientes";
    }

    @GetMapping("/cuentas")
    public String cuentas(@RequestParam(required = false) String cuenta, Model model) {
        if (cuenta != null && !cuenta.isBlank()) {
            try {
                Cuenta encontrada = cajeroService.buscarCuenta(cuenta);
                model.addAttribute("cuenta", encontrada);
                model.addAttribute("cliente", cajeroService.buscarClienteDeCuenta(encontrada));
                model.addAttribute("movimientos", cajeroService.movimientosDeCuenta(encontrada));
            } catch (NegocioException e) {
                model.addAttribute(Avisos.ERROR, e.getMessage());
            }
        }
        model.addAttribute("consulta", cuenta);
        return "cajero_cuentas";
    }

    @PostMapping("/cuentas/estado")
    public String cambiarEstado(@RequestParam String cuenta, @RequestParam String estado,
                                HttpSession session, RedirectAttributes ra) {
        try {
            cajeroService.cambiarEstadoCuenta(Sesion.idUsuario(session), cuenta, estado);
            ra.addFlashAttribute(Avisos.OK, "La cuenta " + cuenta + " ahora está " + estado.toLowerCase() + ".");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:/cajero/cuentas?cuenta=" + cuenta;
    }

    private void cargarCuenta(String numero, Model model) {
        model.addAttribute("consulta", numero);
        if (numero != null && !numero.isBlank()) {
            try {
                Cuenta cuenta = cajeroService.buscarCuenta(numero);
                model.addAttribute("cuenta", cuenta);
                model.addAttribute("cliente", cajeroService.buscarClienteDeCuenta(cuenta));
            } catch (NegocioException e) {
                model.addAttribute(Avisos.ERROR, e.getMessage());
            }
        }
    }
}
