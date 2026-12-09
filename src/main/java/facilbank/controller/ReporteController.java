package facilbank.controller;

import facilbank.util.Reloj;

import facilbank.model.Credito;
import facilbank.model.Filtro;
import facilbank.model.Reporte;
import facilbank.patterns.strategy.ExportadorReporte;
import facilbank.service.AdminService;
import facilbank.service.AsesorService;
import facilbank.service.AuditoriaService;
import facilbank.service.CajeroService;
import facilbank.service.CuentaService;
import facilbank.service.RegistroActividad;
import facilbank.service.ReporteService;
import facilbank.service.SolicitudService;
import facilbank.service.UsuarioAdminService;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/reportes")
public class ReporteController {

    private static final String FORMATO_EXCEL = "excel";

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ReporteService reporteService;
    private final CuentaService cuentaService;
    private final CajeroService cajeroService;
    private final AsesorService asesorService;
    private final AuditoriaService auditoriaService;
    private final RegistroActividad registro;
    private final AdminService adminService;
    private final UsuarioAdminService usuarioAdminService;
    private final SolicitudService solicitudService;

    public ReporteController(ReporteService reporteService, CuentaService cuentaService,
                             CajeroService cajeroService, AsesorService asesorService,
                             AuditoriaService auditoriaService, RegistroActividad registro,
                             AdminService adminService, UsuarioAdminService usuarioAdminService,
                             SolicitudService solicitudService) {
        this.adminService = adminService;
        this.usuarioAdminService = usuarioAdminService;
        this.solicitudService = solicitudService;
        this.reporteService = reporteService;
        this.cuentaService = cuentaService;
        this.cajeroService = cajeroService;
        this.asesorService = asesorService;
        this.auditoriaService = auditoriaService;
        this.registro = registro;
    }

    @GetMapping("/cliente/movimientos")
    public ResponseEntity<byte[]> movimientosCliente(@ModelAttribute Filtro filtro,
                                                     @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                                     HttpSession session) {
        int idCliente = Sesion.idCliente(session);
        Reporte reporte = reporteService.movimientos("Estado de cuenta", rango(filtro),
                cuentaService.listarMovimientosParaReporte(idCliente, filtro));
        return descargar(reporte, formato, session, "Estado de cuenta");
    }

    @GetMapping("/cajero/operaciones")
    public ResponseEntity<byte[]> operacionesCajero(@RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                                    HttpSession session) {
        int idCajero = Sesion.idUsuario(session);
        Reporte reporte = reporteService.movimientos("Operaciones de caja del día",
                "Cajero: " + session.getAttribute(Sesion.USUARIO) + " · " + Reloj.hoy().format(DIA),
                cajeroService.operacionesDelDia(idCajero));
        return descargar(reporte, formato, session, "Operaciones de caja");
    }

    @GetMapping("/cajero/clientes")
    public ResponseEntity<byte[]> clientesCajero(@ModelAttribute Filtro filtro,
                                                 @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                                 HttpSession session) {
        Filtro completo = ampliar(filtro);
        Reporte reporte = reporteService.clientes(rango(filtro),
                cajeroService.buscarClientes(completo).getContenido());
        return descargar(reporte, formato, session, "Clientes");
    }

    @GetMapping("/asesor/creditos")
    public ResponseEntity<byte[]> creditosAsesor(@ModelAttribute Filtro filtro,
                                                 @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                                 @RequestParam(defaultValue = "todos") String alcance,
                                                 HttpSession session) {
        var creditos = switch (alcance) {
            case "pendientes" -> asesorService.listarPendientes();
            case "resueltas" -> asesorService.listarResueltas();
            default -> asesorService.listarTodos();
        };
        Reporte reporte = reporteService.creditos(rango(filtro), asesorService.filtrar(creditos, filtro));
        return descargar(reporte, formato, session, "Créditos");
    }

    @GetMapping("/asesor/cronograma/{idCredito}")
    public ResponseEntity<byte[]> cronograma(@PathVariable int idCredito,
                                             @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                             HttpSession session) {
        Credito credito = asesorService.obtenerCredito(idCredito);
        Reporte reporte = reporteService.cronograma(credito, asesorService.cronograma(credito));
        return descargar(reporte, formato, session, "Cronograma del crédito " + idCredito);
    }

    @GetMapping("/auditor/transacciones")
    public ResponseEntity<byte[]> transacciones(@ModelAttribute Filtro filtro,
                                                @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                                HttpSession session) {
        Reporte reporte = reporteService.transacciones(rango(filtro),
                auditoriaService.transaccionesParaReporte(filtro));
        return descargar(reporte, formato, session, "Transacciones");
    }

    @GetMapping("/auditor/bitacora")
    public ResponseEntity<byte[]> bitacora(@ModelAttribute Filtro filtro,
                                           @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                           HttpSession session) {
        Reporte reporte = reporteService.bitacora(rango(filtro), auditoriaService.bitacoraParaReporte(filtro));
        return descargar(reporte, formato, session, "Bitácora");
    }

    @GetMapping("/auditor/riesgos")
    public ResponseEntity<byte[]> riesgos(@ModelAttribute Filtro filtro,
                                          @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                          HttpSession session) {
        Reporte reporte = reporteService.alertas(rango(filtro), auditoriaService.evaluarRiesgos(filtro));
        return descargar(reporte, formato, session, "Riesgos");
    }

    @GetMapping("/admin/usuarios")
    public ResponseEntity<byte[]> usuarios(@ModelAttribute Filtro filtro,
                                           @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                           HttpSession session) {
        Reporte reporte = reporteService.usuarios(rango(filtro), usuarioAdminService.paraReporte(filtro));
        return descargar(reporte, formato, session, "Usuarios");
    }

    @GetMapping("/admin/clientes")
    public ResponseEntity<byte[]> clientesAdmin(@ModelAttribute Filtro filtro,
                                                @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                                HttpSession session) {
        Reporte reporte = reporteService.clientes(rango(filtro), adminService.clientesParaReporte(filtro));
        return descargar(reporte, formato, session, "Clientes (administración)");
    }

    @GetMapping("/admin/cuentas")
    public ResponseEntity<byte[]> cuentasAdmin(@ModelAttribute Filtro filtro,
                                               @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                               HttpSession session) {
        Reporte reporte = reporteService.cuentas(rango(filtro), adminService.cuentasParaReporte(filtro));
        return descargar(reporte, formato, session, "Cuentas bancarias");
    }

    @GetMapping("/admin/solicitudes")
    public ResponseEntity<byte[]> solicitudesAdmin(@ModelAttribute Filtro filtro,
                                                   @RequestParam(defaultValue = FORMATO_EXCEL) String formato,
                                                   HttpSession session) {
        Reporte reporte = reporteService.solicitudes(rango(filtro), solicitudService.paraReporte(filtro));
        return descargar(reporte, formato, session, "Solicitudes de apertura");
    }

    private Filtro ampliar(Filtro filtro) {
        filtro.setPagina(1);
        filtro.setTamano(100);
        return filtro;
    }

    private String rango(Filtro filtro) {
        if (filtro.getDesde() == null && filtro.getHasta() == null) {
            return "Todos los registros disponibles";
        }
        String desde = filtro.getDesde() == null ? "el inicio" : filtro.getDesde().format(DIA);
        String hasta = filtro.getHasta() == null ? "hoy" : filtro.getHasta().format(DIA);
        return "Del " + desde + " al " + hasta;
    }

    private ResponseEntity<byte[]> descargar(Reporte reporte, String formato, HttpSession session,
                                             String descripcion) {
        ExportadorReporte exportador = reporteService.exportador(formato);
        byte[] contenido = exportador.exportar(reporte);
        String nombre = reporte.nombreArchivo(exportador.extension());
        registro.registrar((Integer) session.getAttribute(Sesion.ID_USUARIO), "DESCARGA_REPORTE",
                descripcion + " en formato " + exportador.formato() + " ("
                        + reporte.getFilas().size() + " filas)");
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(MediaType.parseMediaType(exportador.tipoContenido()));
        cabeceras.setContentDispositionFormData("attachment", nombre);
        cabeceras.setContentLength(contenido.length);
        cabeceras.add(HttpHeaders.CACHE_CONTROL, "no-store");
        cabeceras.add("X-Content-Type-Options", "nosniff");
        cabeceras.setAcceptCharset(java.util.List.of(StandardCharsets.UTF_8));
        return new ResponseEntity<>(contenido, cabeceras, org.springframework.http.HttpStatus.OK);
    }
}
