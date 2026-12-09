package facilbank.service;

import facilbank.dao.RolDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Permiso;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class PermisoService {

    public static final List<String> AREAS_PROTEGIDAS =
            List.of("/cliente", "/asesor", "/cajero", "/auditor", "/admin", "/reportes");

    private final RolDAO rolDAO = DAOFactory.getRolDAO();
    private final Map<String, List<Permiso>> cache = new ConcurrentHashMap<>();

    public List<Permiso> permisosDe(String rol) {
        if (rol == null) return List.of();
        return cache.computeIfAbsent(rol, rolDAO::permisosDeRol);
    }

    public List<String> codigosDe(String rol) {
        return permisosDe(rol).stream().map(Permiso::getCodigo).toList();
    }

    public boolean tiene(String rol, String codigo) {
        return permisosDe(rol).stream().anyMatch(p -> p.getCodigo().equals(codigo));
    }

    public boolean puedeAcceder(String rol, String ruta) {
        return permisosDe(rol).stream().anyMatch(p -> p.cubre(ruta));
    }

    public boolean esRutaProtegida(String ruta) {
        return AREAS_PROTEGIDAS.stream().anyMatch(a -> ruta.equals(a) || ruta.startsWith(a + "/"));
    }

    public Optional<String> inicioDe(String rol) {
        return permisosDe(rol).stream()
                .map(Permiso::getRutaPrincipal)
                .filter(r -> !r.startsWith("/reportes"))
                .findFirst();
    }

    public void invalidar() {
        cache.clear();
    }
}
