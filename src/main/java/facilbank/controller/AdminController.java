package facilbank.controller;

import facilbank.model.Cliente;
import facilbank.model.Filtro;
import facilbank.model.Rol;
import facilbank.model.Usuario;
import facilbank.model.UsuarioForm;
import facilbank.service.AdminService;
import facilbank.service.NegocioException;
import facilbank.service.RegistroActividad;
import facilbank.service.RolService;
import facilbank.service.UsuarioAdminService;
import facilbank.util.Json;
import facilbank.util.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final String ROLES = "redirect:/admin/roles";
    private static final String USUARIOS = "redirect:/admin/usuarios";
    private static final String VISTA_ROL = "admin_rol";
    private static final String VISTA_USUARIO = "admin_usuario";

    private final AdminService adminService;
    private final RolService rolService;
    private final UsuarioAdminService usuarioService;
    private final RegistroActividad registro;

    public AdminController(AdminService adminService, RolService rolService, UsuarioAdminService usuarioService,
                           RegistroActividad registro) {
        this.adminService = adminService;
        this.rolService = rolService;
        this.usuarioService = usuarioService;
        this.registro = registro;
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        model.addAttribute("totalUsuarios", adminService.totalUsuarios());
        model.addAttribute("trabajadores", adminService.totalTrabajadores());
        model.addAttribute("bloqueados", adminService.usuariosBloqueados());
        model.addAttribute("totalClientes", adminService.totalClientes());
        model.addAttribute("cuentasActivas", adminService.cuentasActivas());
        model.addAttribute("pendientes", adminService.solicitudesPendientes());
        model.addAttribute("porActivar", adminService.solicitudesPorActivar());
        model.addAttribute("roles", rolService.listar());
        model.addAttribute("porRol", Json.valores(adminService.usuariosPorRol()));
        model.addAttribute("porEstado", Json.valores(adminService.solicitudesPorEstado()));
        model.addAttribute("porTipo", Json.valores(adminService.cuentasPorTipo()));
        model.addAttribute("nuevos", Json.valores(adminService.clientesNuevosPorMes()));
        model.addAttribute("recientes", adminService.solicitudesRecientes());
        return "admin_panel";
    }

    @GetMapping("/roles")
    public String roles(Model model) {
        model.addAttribute("roles", rolService.listarConResumen());
        model.addAttribute("catalogo", rolService.catalogo());
        model.addAttribute("modulos", RolService.MODULOS);
        return "admin_roles";
    }

    @GetMapping("/roles/nuevo")
    public String nuevoRol(Model model) {
        Rol rol = new Rol();
        rol.setPermisos(List.of());
        return formularioRol(rol, true, model);
    }

    @PostMapping("/roles/nuevo")
    public String crearRol(@RequestParam String nombre, @RequestParam String etiqueta,
                           @RequestParam(required = false) String descripcion,
                           @RequestParam(required = false) List<String> permisos,
                           HttpSession session, HttpServletRequest request, Model model, RedirectAttributes ra) {
        try {
            Rol rol = rolService.crear(nombre, etiqueta, descripcion, permisos, Sesion.idUsuario(session),
                    registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Rol " + rol.getEtiqueta() + " creado. Ya puedes asignarlo a usuarios.");
            return ROLES;
        } catch (NegocioException e) {
            Rol rol = new Rol();
            rol.setNombre(nombre);
            rol.setEtiqueta(etiqueta);
            rol.setDescripcion(descripcion);
            rol.setPermisos(permisos == null ? List.of() : permisos);
            model.addAttribute(Avisos.ERROR, e.getMessage());
            return formularioRol(rol, true, model);
        }
    }

    @GetMapping("/roles/{idRol}")
    public String editarRol(@PathVariable int idRol, Model model) {
        return formularioRol(rolService.obtener(idRol), false, model);
    }

    @PostMapping("/roles/{idRol}")
    public String actualizarRol(@PathVariable int idRol, @RequestParam String etiqueta,
                                @RequestParam(required = false) String descripcion,
                                @RequestParam(defaultValue = "false") boolean activo,
                                @RequestParam(required = false) List<String> permisos,
                                HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            rolService.actualizar(idRol, etiqueta, descripcion, activo, permisos, Sesion.idUsuario(session),
                    registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Rol actualizado. Los cambios se aplican de inmediato a sus usuarios.");
            return ROLES;
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
            return "redirect:/admin/roles/" + idRol;
        }
    }

    @PostMapping("/roles/{idRol}/eliminar")
    public String eliminarRol(@PathVariable int idRol, HttpSession session, HttpServletRequest request,
                              RedirectAttributes ra) {
        try {
            rolService.eliminar(idRol, Sesion.idUsuario(session), registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Rol eliminado.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return ROLES;
    }

    private String formularioRol(Rol rol, boolean nuevo, Model model) {
        model.addAttribute("rol", rol);
        model.addAttribute("nuevo", nuevo);
        model.addAttribute("catalogo", rolService.catalogo());
        model.addAttribute("modulos", RolService.MODULOS);
        return VISTA_ROL;
    }

    @GetMapping("/usuarios")
    public String usuarios(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", usuarioService.buscar(filtro));
        model.addAttribute("roles", rolService.listar());
        model.addAttribute("estados", UsuarioAdminService.ESTADOS);
        return "admin_usuarios";
    }

    @GetMapping("/usuarios/nuevo")
    public String nuevoUsuario(Model model) {
        model.addAttribute("form", new UsuarioForm());
        model.addAttribute("roles", rolService.rolesDeTrabajadores());
        model.addAttribute("nuevo", true);
        model.addAttribute("esPropio", false);
        return VISTA_USUARIO;
    }

    @PostMapping("/usuarios/nuevo")
    public String crearUsuario(@ModelAttribute("form") UsuarioForm form, HttpSession session,
                               HttpServletRequest request, Model model, RedirectAttributes ra) {
        try {
            Usuario u = usuarioService.crear(form, Sesion.idUsuario(session), registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Usuario " + u.getUsername() + " creado. Comparte la contraseña inicial de forma segura.");
            return USUARIOS;
        } catch (NegocioException e) {
            form.setPassword(null);
            model.addAttribute(Avisos.ERROR, e.getMessage());
            model.addAttribute("roles", rolService.rolesDeTrabajadores());
            model.addAttribute("nuevo", true);
            model.addAttribute("esPropio", false);
            return VISTA_USUARIO;
        }
    }

    @GetMapping("/usuarios/{idUsuario}")
    public String editarUsuario(@PathVariable int idUsuario, HttpSession session, Model model) {
        Usuario u = usuarioService.obtener(idUsuario);
        UsuarioForm form = new UsuarioForm();
        form.setUsername(u.getUsername());
        form.setNombreCompleto(u.getNombreCompleto());
        form.setRol(u.getRol());
        form.setActivo(u.isActivo());
        model.addAttribute("usuario", u);
        model.addAttribute("form", form);
        model.addAttribute("roles", rolService.rolesDeTrabajadores());
        model.addAttribute("nuevo", false);
        model.addAttribute("esPropio", idUsuario == Sesion.idUsuario(session));
        return VISTA_USUARIO;
    }

    @PostMapping("/usuarios/{idUsuario}")
    public String actualizarUsuario(@PathVariable int idUsuario, @ModelAttribute UsuarioForm form,
                                    HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            usuarioService.actualizar(idUsuario, form, Sesion.idUsuario(session), registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Usuario actualizado.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:/admin/usuarios/" + idUsuario;
    }

    @PostMapping("/usuarios/{idUsuario}/bloqueo")
    public String bloqueo(@PathVariable int idUsuario, @RequestParam boolean bloquear, HttpSession session,
                          HttpServletRequest request, RedirectAttributes ra) {
        try {
            usuarioService.cambiarBloqueo(idUsuario, bloquear, Sesion.idUsuario(session), registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, bloquear ? "Usuario bloqueado. Su sesión se cerrará en su próxima acción."
                    : "Usuario desbloqueado. Ya puede ingresar.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:/admin/usuarios/" + idUsuario;
    }

    @PostMapping("/usuarios/{idUsuario}/clave")
    public String clave(@PathVariable int idUsuario, @RequestParam String nueva, @RequestParam String confirmacion,
                        HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        try {
            usuarioService.restablecerClave(idUsuario, nueva, confirmacion, Sesion.idUsuario(session),
                    registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "Contraseña restablecida.");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        return "redirect:/admin/usuarios/" + idUsuario;
    }

    @GetMapping("/clientes")
    public String clientes(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", adminService.buscarClientes(filtro));
        return "admin_clientes";
    }

    @GetMapping("/clientes/{idCliente}")
    public String cliente(@PathVariable int idCliente, Model model) {
        Cliente cliente = adminService.obtenerCliente(idCliente);
        model.addAttribute("cliente", cliente);
        model.addAttribute("usuario", cliente.getIdUsuario() == 0 ? null : usuarioService.obtener(cliente.getIdUsuario()));
        model.addAttribute("cuentas", adminService.cuentasDeCliente(idCliente));
        model.addAttribute("solicitud", adminService.solicitudDeCliente(idCliente).orElse(null));
        return "admin_cliente";
    }

    @GetMapping("/cuentas")
    public String cuentas(@ModelAttribute("filtro") Filtro filtro, Model model) {
        model.addAttribute("pagina", adminService.buscarCuentas(filtro));
        model.addAttribute("estados", AdminService.ESTADOS_CUENTA);
        return "admin_cuentas";
    }

    @PostMapping("/cuentas/estado")
    public String estadoCuenta(@RequestParam String cuenta, @RequestParam String estado,
                               @RequestParam(required = false) String volver, HttpSession session,
                               HttpServletRequest request, RedirectAttributes ra) {
        try {
            adminService.cambiarEstadoCuenta(cuenta, estado, Sesion.idUsuario(session), registro.ip(request));
            ra.addFlashAttribute(Avisos.OK, "La cuenta " + cuenta + " ahora está " + estado.toLowerCase() + ".");
        } catch (NegocioException e) {
            ra.addFlashAttribute(Avisos.ERROR, e.getMessage());
        }
        boolean volverValido = volver != null && volver.matches("/admin/(clientes/\\d+|cuentas)");
        return "redirect:" + (volverValido ? volver : "/admin/cuentas");
    }

    @GetMapping("/reportes")
    public String reportes(Model model) {
        model.addAttribute("totalUsuarios", adminService.totalUsuarios());
        model.addAttribute("totalClientes", adminService.totalClientes());
        model.addAttribute("cuentasActivas", adminService.cuentasActivas());
        model.addAttribute("pendientes", adminService.solicitudesPendientes());
        model.addAttribute("porRol", adminService.usuariosPorRol());
        model.addAttribute("porEstado", adminService.solicitudesPorEstado());
        model.addAttribute("porTipo", adminService.cuentasPorTipo());
        model.addAttribute("nuevos", adminService.clientesNuevosPorMes());
        model.addAttribute("roles", rolService.listar());
        return "admin_reportes";
    }
}
