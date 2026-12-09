package facilbank.dao.impl;

import facilbank.dao.DAOException;
import facilbank.dao.RolDAO;
import facilbank.model.Permiso;
import facilbank.model.Rol;
import facilbank.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RolDAOImpl implements RolDAO {

    private static final Logger LOG = LoggerFactory.getLogger(RolDAOImpl.class);

    private static final String SELECT_ROL =
            "SELECT r.id_rol, r.nombre, r.etiqueta, r.descripcion, r.sistema, r.activo, r.fecha_creacion, "
          + "(SELECT COUNT(*) FROM usuario u WHERE u.id_rol = r.id_rol) AS total_usuarios "
          + "FROM rol r ";
    private static final String SELECT_PERMISO =
            "SELECT p.id_permiso, p.codigo, p.nombre, p.modulo, p.descripcion, p.rutas, p.orden FROM permiso p ";

    @Override
    public List<Rol> listar() {
        List<Rol> roles = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(SELECT_ROL + "ORDER BY r.sistema DESC, r.id_rol");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) roles.add(mapearRol(rs));
        } catch (SQLException e) {
            throw new DAOException("Error al listar roles", e);
        }
        for (Rol rol : roles) {
            rol.setPermisos(permisosDeRol(rol.getNombre()).stream().map(Permiso::getCodigo).toList());
        }
        return roles;
    }

    @Override
    public Optional<Rol> buscarPorId(int idRol) {
        return buscarRol(SELECT_ROL + "WHERE r.id_rol = ?", ps -> ps.setInt(1, idRol));
    }

    @Override
    public Optional<Rol> buscarPorNombre(String nombre) {
        return buscarRol(SELECT_ROL + "WHERE r.nombre = ?", ps -> ps.setString(1, nombre));
    }

    private Optional<Rol> buscarRol(String sql, Parametros parametros) {
        Rol rol = null;
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            parametros.aplicar(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) rol = mapearRol(rs);
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar el rol", e);
        }
        if (rol == null) return Optional.empty();
        rol.setPermisos(permisosDeRol(rol.getNombre()).stream().map(Permiso::getCodigo).toList());
        return Optional.of(rol);
    }

    @Override
    public void insertar(Rol rol) {
        String sql = "INSERT INTO rol (nombre, etiqueta, descripcion, sistema, activo) VALUES (?,?,?,FALSE,?)";
        try (PreparedStatement ps = conexion().prepareStatement(sql, new String[]{"id_rol"})) {
            ps.setString(1, rol.getNombre());
            ps.setString(2, rol.getEtiqueta());
            ps.setString(3, rol.getDescripcion());
            ps.setBoolean(4, rol.isActivo());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) rol.setIdRol(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al crear el rol", e);
        }
    }

    @Override
    public void actualizar(Rol rol) {
        String sql = "UPDATE rol SET etiqueta = ?, descripcion = ?, activo = ? WHERE id_rol = ?";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setString(1, rol.getEtiqueta());
            ps.setString(2, rol.getDescripcion());
            ps.setBoolean(3, rol.isActivo());
            ps.setInt(4, rol.getIdRol());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al actualizar el rol", e);
        }
    }

    @Override
    public void eliminar(int idRol) {
        try (PreparedStatement ps = conexion().prepareStatement(
                "DELETE FROM rol WHERE id_rol = ? AND sistema = FALSE "
              + "AND NOT EXISTS (SELECT 1 FROM usuario u WHERE u.id_rol = rol.id_rol)")) {
            ps.setInt(1, idRol);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al eliminar el rol", e);
        }
    }

    @Override
    public List<Permiso> listarPermisos() {
        List<Permiso> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(SELECT_PERMISO + "ORDER BY p.orden");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapearPermiso(rs));
        } catch (SQLException e) {
            throw new DAOException("Error al listar permisos", e);
        }
        return lista;
    }

    @Override
    public List<Permiso> permisosDeRol(String nombreRol) {
        String sql = SELECT_PERMISO + "JOIN rol_permiso rp ON rp.id_permiso = p.id_permiso "
                   + "JOIN rol r ON r.id_rol = rp.id_rol WHERE r.nombre = ? AND r.activo = TRUE ORDER BY p.orden";
        List<Permiso> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setString(1, nombreRol);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearPermiso(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al leer los permisos del rol", e);
        }
        return lista;
    }

    @Override
    public void reemplazarPermisos(int idRol, List<String> codigos) {
        Connection conn = null;
        try {
            conn = ConexionBD.getInstancia().nuevaConexion();
            conn.setAutoCommit(false);
            try (PreparedStatement borrar = conn.prepareStatement("DELETE FROM rol_permiso WHERE id_rol = ?")) {
                borrar.setInt(1, idRol);
                borrar.executeUpdate();
            }
            try (PreparedStatement insertar = conn.prepareStatement(
                    "INSERT INTO rol_permiso (id_rol, id_permiso) SELECT ?, id_permiso FROM permiso WHERE codigo = ?")) {
                for (String codigo : codigos) {
                    insertar.setInt(1, idRol);
                    insertar.setString(2, codigo);
                    insertar.addBatch();
                }
                insertar.executeBatch();
            }
            conn.commit();
        } catch (SQLException e) {
            revertir(conn);
            throw new DAOException("Error al guardar los permisos del rol", e);
        } finally {
            cerrar(conn);
        }
    }

    @FunctionalInterface
    private interface Parametros { void aplicar(PreparedStatement ps) throws SQLException; }

    private Connection conexion() throws SQLException {
        return ConexionBD.getInstancia().getConexion();
    }

    private void revertir(Connection conn) {
        try {
            if (conn != null) conn.rollback();
        } catch (SQLException ignorada) {
            LOG.warn("No se pudo revertir el cambio de permisos");
        }
    }

    private void cerrar(Connection conn) {
        try {
            if (conn != null) conn.close();
        } catch (SQLException ignorada) {
            LOG.warn("No se pudo cerrar la conexión de permisos");
        }
    }

    private Rol mapearRol(ResultSet rs) throws SQLException {
        Rol r = new Rol();
        r.setIdRol(rs.getInt("id_rol"));
        r.setNombre(rs.getString("nombre"));
        r.setEtiqueta(rs.getString("etiqueta"));
        r.setDescripcion(rs.getString("descripcion"));
        r.setSistema(rs.getBoolean("sistema"));
        r.setActivo(rs.getBoolean("activo"));
        Timestamp creado = rs.getTimestamp("fecha_creacion");
        r.setFechaCreacion(creado == null ? null : creado.toLocalDateTime());
        r.setTotalUsuarios(rs.getInt("total_usuarios"));
        return r;
    }

    private Permiso mapearPermiso(ResultSet rs) throws SQLException {
        Permiso p = new Permiso();
        p.setIdPermiso(rs.getInt("id_permiso"));
        p.setCodigo(rs.getString("codigo"));
        p.setNombre(rs.getString("nombre"));
        p.setModulo(rs.getString("modulo"));
        p.setDescripcion(rs.getString("descripcion"));
        p.setRutas(rs.getString("rutas"));
        p.setOrden(rs.getInt("orden"));
        return p;
    }
}
