package facilbank.dao;

import facilbank.model.Permiso;
import facilbank.model.Rol;
import java.util.List;
import java.util.Optional;

public interface RolDAO {
    List<Rol> listar();
    Optional<Rol> buscarPorId(int idRol);
    Optional<Rol> buscarPorNombre(String nombre);
    void insertar(Rol rol);
    void actualizar(Rol rol);
    void eliminar(int idRol);
    List<Permiso> listarPermisos();
    List<Permiso> permisosDeRol(String nombreRol);
    void reemplazarPermisos(int idRol, List<String> codigos);
}
