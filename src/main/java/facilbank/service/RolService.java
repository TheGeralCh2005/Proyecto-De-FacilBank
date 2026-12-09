package facilbank.service;

import facilbank.dao.RolDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.ModuloResumen;
import facilbank.model.Permiso;
import facilbank.model.Rol;
import facilbank.util.Roles;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class RolService {

    public static final Map<String, String> MODULOS = Map.of(
            "ADMIN", "Administración", "CAJERO", "Ventanilla", "ASESOR", "Créditos",
            "AUDITOR", "Auditoría", "CLIENTE", "Banca en línea");
    private static final List<String> PERMISOS_ADMIN_OBLIGATORIOS = List.of("ADMIN_ROLES", "ADMIN_USUARIOS");
    private static final String ROL = "Rol ";

    private final RolDAO rolDAO = DAOFactory.getRolDAO();
    private final PermisoService permisoService;
    private final RegistroActividad registro;

    public RolService(PermisoService permisoService, RegistroActividad registro) {
        this.permisoService = permisoService;
        this.registro = registro;
    }

    public List<Rol> listar() {
        return rolDAO.listar();
    }

    public List<Rol> listarConResumen() {
        Map<String, List<Permiso>> grupos = catalogo();
        List<Rol> roles = rolDAO.listar();
        for (Rol rol : roles) {
            List<ModuloResumen> resumen = new ArrayList<>();
            for (Map.Entry<String, List<Permiso>> grupo : grupos.entrySet()) {
                int asignados = (int) grupo.getValue().stream().filter(p -> rol.getPermisos().contains(p.getCodigo())).count();
                if (asignados > 0) {
                    resumen.add(new ModuloResumen(MODULOS.getOrDefault(grupo.getKey(), grupo.getKey()), asignados,
                            grupo.getValue().size()));
                }
            }
            rol.setModulos(resumen);
        }
        return roles;
    }

    public List<Rol> rolesDeTrabajadores() {
        return rolDAO.listar().stream().filter(r -> r.isActivo() && !r.isEsCliente()).toList();
    }

    public Rol obtener(int idRol) {
        return rolDAO.buscarPorId(idRol).orElseThrow(() -> new NegocioException("El rol no existe."));
    }

    public Map<String, List<Permiso>> catalogo() {
        Map<String, List<Permiso>> grupos = new LinkedHashMap<>();
        for (Permiso p : rolDAO.listarPermisos()) {
            grupos.computeIfAbsent(p.getModulo(), k -> new ArrayList<>()).add(p);
        }
        return grupos;
    }

    public Rol crear(String nombre, String etiqueta, String descripcion, List<String> permisos,
                     int idAdmin, String ip) {
        String codigo = nombre == null ? "" : nombre.trim().toUpperCase().replace(' ', '_');
        if (!codigo.matches("[A-Z][A-Z0-9_]{2,29}")) {
            throw new NegocioException("El código del rol debe tener de 3 a 30 letras mayúsculas, números o guion bajo.");
        }
        if (rolDAO.buscarPorNombre(codigo).isPresent()) {
            throw new NegocioException("Ya existe un rol con el código " + codigo + ".");
        }
        Rol rol = new Rol();
        rol.setNombre(codigo);
        rol.setEtiqueta(validarEtiqueta(etiqueta));
        rol.setDescripcion(validarDescripcion(descripcion));
        rol.setActivo(true);
        List<String> elegidos = validarPermisos(rol, permisos);
        rolDAO.insertar(rol);
        rolDAO.reemplazarPermisos(rol.getIdRol(), elegidos);
        permisoService.invalidar();
        registro.registrar(idAdmin, "ROL_CREADO", ROL + codigo + " creado con " + elegidos.size()
                + " permisos: " + String.join(", ", elegidos), RegistroActividad.AVISO, ip);
        return rol;
    }

    public void actualizar(int idRol, String etiqueta, String descripcion, boolean activo, List<String> permisos,
                           int idAdmin, String ip) {
        Rol rol = obtener(idRol);
        if (!activo && (rol.isEsAdmin() || rol.isEsCliente())) {
            throw new NegocioException("El rol " + rol.getEtiqueta() + " no se puede desactivar.");
        }
        List<String> antes = rol.getPermisos();
        rol.setEtiqueta(validarEtiqueta(etiqueta));
        rol.setDescripcion(validarDescripcion(descripcion));
        rol.setActivo(activo);
        List<String> elegidos = validarPermisos(rol, permisos);
        rolDAO.actualizar(rol);
        rolDAO.reemplazarPermisos(idRol, elegidos);
        permisoService.invalidar();
        List<String> agregados = elegidos.stream().filter(p -> !antes.contains(p)).toList();
        List<String> quitados = antes.stream().filter(p -> !elegidos.contains(p)).toList();
        registro.registrar(idAdmin, "PERMISOS_ROL", ROL + rol.getNombre() + (activo ? " activo" : " desactivado")
                + ". Agregados: " + (agregados.isEmpty() ? "ninguno" : String.join(", ", agregados))
                + ". Quitados: " + (quitados.isEmpty() ? "ninguno" : String.join(", ", quitados)),
                RegistroActividad.AVISO, ip);
    }

    public void eliminar(int idRol, int idAdmin, String ip) {
        Rol rol = obtener(idRol);
        if (rol.isSistema()) {
            throw new NegocioException("Los roles base del banco no se pueden eliminar.");
        }
        if (rol.getTotalUsuarios() > 0) {
            throw new NegocioException("No puedes eliminar el rol porque tiene " + rol.getTotalUsuarios()
                    + " usuario(s) asignado(s). Reasígnalos primero.");
        }
        rolDAO.eliminar(idRol);
        permisoService.invalidar();
        registro.registrar(idAdmin, "ROL_ELIMINADO", ROL + rol.getNombre() + " eliminado", RegistroActividad.ALERTA, ip);
    }

    private List<String> validarPermisos(Rol rol, List<String> solicitados) {
        List<String> pedidos = solicitados == null ? new ArrayList<>() : new ArrayList<>(solicitados);
        List<String> validos = new ArrayList<>();
        for (Permiso p : rolDAO.listarPermisos()) {
            boolean deCliente = Roles.CLIENTE.equals(p.getModulo());
            if (pedidos.contains(p.getCodigo()) && deCliente == rol.isEsCliente()) {
                validos.add(p.getCodigo());
            }
        }
        if (rol.isEsAdmin()) {
            for (String obligatorio : PERMISOS_ADMIN_OBLIGATORIOS) {
                if (!validos.contains(obligatorio)) validos.add(obligatorio);
            }
        }
        if (validos.isEmpty()) {
            throw new NegocioException("Asigna al menos una funcionalidad al rol.");
        }
        return validos;
    }

    private String validarEtiqueta(String etiqueta) {
        String e = etiqueta == null ? "" : etiqueta.trim();
        if (e.length() < 3 || e.length() > 60) {
            throw new NegocioException("El nombre visible del rol debe tener entre 3 y 60 caracteres.");
        }
        return e;
    }

    private String validarDescripcion(String descripcion) {
        String d = descripcion == null ? "" : descripcion.trim();
        if (d.length() > 200) {
            throw new NegocioException("La descripción no puede superar los 200 caracteres.");
        }
        return d.isEmpty() ? null : d;
    }
}
