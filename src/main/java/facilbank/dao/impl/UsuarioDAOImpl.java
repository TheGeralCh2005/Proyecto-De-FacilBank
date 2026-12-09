package facilbank.dao.impl;

import facilbank.dao.DAOException;
import facilbank.dao.UsuarioDAO;
import facilbank.model.Filtro;
import facilbank.model.Usuario;
import facilbank.model.ValorEtiqueta;
import facilbank.util.ConexionBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioDAOImpl implements UsuarioDAO {

    private static final String DESDE =
            "FROM usuario u JOIN rol r ON r.id_rol = u.id_rol "
          + "LEFT JOIN LATERAL (SELECT s.estado FROM solicitud_apertura s JOIN cliente c ON c.id_cliente = s.id_cliente "
          + "WHERE c.id_usuario = u.id_usuario ORDER BY s.id_solicitud DESC LIMIT 1) sol ON TRUE ";

    private static final String ESTADO_ACCESO =
            "CASE WHEN NOT u.activo THEN 'INACTIVO' WHEN u.bloqueado THEN 'BLOQUEADO' "
          + "WHEN sol.estado = 'PENDIENTE' THEN 'PENDIENTE' WHEN sol.estado = 'APROBADA' THEN 'POR_ACTIVAR' "
          + "WHEN sol.estado = 'RECHAZADA' THEN 'RECHAZADO' ELSE 'ACTIVO' END";

    private static final String SELECT =
            "SELECT u.id_usuario, u.username, u.password_hash, u.nombre_completo, u.foto_perfil, "
          + "r.nombre AS rol, r.etiqueta AS rol_etiqueta, u.intentos_fallidos, u.bloqueado, u.activo, u.ultimo_acceso, "
          + ESTADO_ACCESO + " AS estado_acceso " + DESDE;

    private static final String INSERT = "INSERT INTO usuario (username, password_hash, nombre_completo, id_rol, activo) "
            + "VALUES (?, ?, ?, (SELECT id_rol FROM rol WHERE nombre = ?), ?)";

    private static final String CONDICIONES =
            "WHERE (CAST(? AS VARCHAR) IS NULL OR LOWER(u.username) LIKE CAST(? AS VARCHAR) "
          + "OR LOWER(COALESCE(u.nombre_completo, '')) LIKE CAST(? AS VARCHAR)) "
          + "AND (CAST(? AS VARCHAR) IS NULL OR r.nombre = CAST(? AS VARCHAR)) "
          + "AND (CAST(? AS VARCHAR) IS NULL OR " + ESTADO_ACCESO + " = CAST(? AS VARCHAR)) ";

    @Override
    public void insertar(Usuario u) {
        try {
            insertarCon(ConexionBD.getInstancia().getConexion(), u);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar usuario", e);
        }
    }

    @Override
    public void insertar(Connection conn, Usuario u) {
        try {
            insertarCon(conn, u);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar usuario", e);
        }
    }

    private void insertarCon(Connection conn, Usuario u) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT, new String[]{"id_usuario"})) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getNombreCompleto());
            ps.setString(4, u.getRol());
            ps.setBoolean(5, u.isActivo());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) u.setIdUsuario(rs.getInt(1));
            }
        }
    }

    @Override
    public List<Usuario> buscar(Filtro filtro) {
        List<Usuario> lista = new ArrayList<>();
        String sql = SELECT + CONDICIONES + "ORDER BY u.id_usuario DESC LIMIT ? OFFSET ?";
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            int i = condiciones(ps, filtro);
            ps.setInt(i++, filtro.getTamano());
            ps.setInt(i, filtro.getOffset());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar usuarios", e);
        }
        return lista;
    }

    @Override
    public int contar(Filtro filtro) {
        String sql = "SELECT COUNT(*) " + DESDE + CONDICIONES;
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            condiciones(ps, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar usuarios", e);
        }
    }

    private int condiciones(PreparedStatement ps, Filtro filtro) throws SQLException {
        String texto = filtro.tieneTexto() ? filtro.getTextoLike() : null;
        String rol = filtro.tieneTipo() ? filtro.getTipo() : null;
        String estado = filtro.tieneNivel() ? filtro.getNivel() : null;
        ps.setString(1, texto);
        ps.setString(2, texto);
        ps.setString(3, texto);
        ps.setString(4, rol);
        ps.setString(5, rol);
        ps.setString(6, estado);
        ps.setString(7, estado);
        return 8;
    }

    @Override
    public void actualizarCuenta(int idUsuario, String nombreCompleto, String rol, boolean activo) {
        ejecutar("UPDATE usuario SET nombre_completo = ?, id_rol = (SELECT id_rol FROM rol WHERE nombre = ?), "
                        + "activo = ? WHERE id_usuario = ?",
                ps -> { ps.setString(1, nombreCompleto); ps.setString(2, rol); ps.setBoolean(3, activo); ps.setInt(4, idUsuario); },
                "Error al actualizar el usuario");
    }

    @Override
    public void cambiarBloqueo(int idUsuario, boolean bloqueado) {
        ejecutar("UPDATE usuario SET bloqueado = ?, intentos_fallidos = 0 WHERE id_usuario = ?",
                ps -> { ps.setBoolean(1, bloqueado); ps.setInt(2, idUsuario); },
                "Error al cambiar el bloqueo del usuario");
    }

    @Override
    public List<ValorEtiqueta> conteoPorRol() {
        List<ValorEtiqueta> lista = new ArrayList<>();
        String sql = "SELECT COALESCE(r.etiqueta, r.nombre), COUNT(u.id_usuario) FROM rol r "
                   + "LEFT JOIN usuario u ON u.id_rol = r.id_rol GROUP BY r.id_rol, r.etiqueta, r.nombre ORDER BY r.id_rol";
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ValorEtiqueta(rs.getString(1), java.math.BigDecimal.valueOf(rs.getLong(2))));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al agrupar usuarios por rol", e);
        }
        return lista;
    }

    @Override
    public int contarPorRol(String rol) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(
                "SELECT COUNT(*) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = ?")) {
            ps.setString(1, rol);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar usuarios", e);
        }
    }

    @Override
    public Optional<Usuario> buscarPorUsername(String username) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement(SELECT + "WHERE u.username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar usuario", e);
        }
    }

    @Override
    public Optional<Usuario> buscarPorId(int idUsuario) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement(SELECT + "WHERE u.id_usuario = ?")) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar usuario", e);
        }
    }

    @Override
    public List<Usuario> listarPorRol(String rol) {
        List<Usuario> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement(SELECT + "WHERE r.nombre = ? ORDER BY u.username")) {
            ps.setString(1, rol);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al listar usuarios", e);
        }
        return lista;
    }

    @Override
    public void registrarIntentoFallido(int idUsuario, int maxIntentos) {
        String sql = "UPDATE usuario SET intentos_fallidos = intentos_fallidos + 1, "
                   + "bloqueado = (intentos_fallidos + 1 >= ?) WHERE id_usuario = ?";
        ejecutar(sql, ps -> { ps.setInt(1, maxIntentos); ps.setInt(2, idUsuario); },
                "Error al registrar intento fallido");
    }

    @Override
    public void reiniciarIntentos(int idUsuario) {
        ejecutar("UPDATE usuario SET intentos_fallidos = 0 WHERE id_usuario = ?",
                ps -> ps.setInt(1, idUsuario), "Error al reiniciar intentos");
    }

    @Override
    public void registrarAcceso(int idUsuario) {
        ejecutar("UPDATE usuario SET ultimo_acceso = NOW() WHERE id_usuario = ?",
                ps -> ps.setInt(1, idUsuario), "Error al registrar el acceso");
    }

    @Override
    public void actualizarFoto(int idUsuario, String ruta) {
        ejecutar("UPDATE usuario SET foto_perfil = ? WHERE id_usuario = ?",
                ps -> { ps.setString(1, ruta); ps.setInt(2, idUsuario); },
                "Error al guardar la foto de perfil");
    }

    @Override
    public void actualizarDatos(int idUsuario, String nombreCompleto) {
        ejecutar("UPDATE usuario SET nombre_completo = ? WHERE id_usuario = ?",
                ps -> { ps.setString(1, nombreCompleto); ps.setInt(2, idUsuario); },
                "Error al actualizar los datos");
    }

    @Override
    public void actualizarPassword(int idUsuario, String passwordHash) {
        ejecutar("UPDATE usuario SET password_hash = ?, intentos_fallidos = 0 WHERE id_usuario = ?",
                ps -> { ps.setString(1, passwordHash); ps.setInt(2, idUsuario); },
                "Error al actualizar la contraseña");
    }

    @Override
    public boolean existeUsername(String username) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("SELECT 1 FROM usuario WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al verificar el usuario", e);
        }
    }

    @FunctionalInterface
    private interface Parametros { void aplicar(PreparedStatement ps) throws SQLException; }

    private void ejecutar(String sql, Parametros parametros, String mensajeError) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            parametros.aplicar(ps);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException(mensajeError, e);
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setIdUsuario(rs.getInt("id_usuario"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setNombreCompleto(rs.getString("nombre_completo"));
        u.setFotoPerfil(rs.getString("foto_perfil"));
        u.setRol(rs.getString("rol"));
        u.setRolEtiqueta(rs.getString("rol_etiqueta"));
        u.setEstadoAcceso(rs.getString("estado_acceso"));
        u.setIntentosFallidos(rs.getInt("intentos_fallidos"));
        u.setBloqueado(rs.getBoolean("bloqueado"));
        u.setActivo(rs.getBoolean("activo"));
        Timestamp acceso = rs.getTimestamp("ultimo_acceso");
        u.setUltimoAcceso(acceso == null ? null : acceso.toLocalDateTime());
        return u;
    }
}
