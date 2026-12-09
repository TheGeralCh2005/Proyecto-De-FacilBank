package facilbank.dao.impl;

import facilbank.dao.DAOException;
import facilbank.dao.SolicitudDAO;
import facilbank.model.Cliente;
import facilbank.model.Filtro;
import facilbank.model.Solicitud;
import facilbank.model.ValorEtiqueta;
import facilbank.util.ConexionBD;
import facilbank.util.Reloj;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SolicitudDAOImpl implements SolicitudDAO {

    private static final String SELECT =
            "SELECT s.id_solicitud, s.codigo, s.id_cliente, s.tipo_cuenta, s.estado, s.motivo, s.id_revisor, "
          + "s.id_cuenta, s.fecha_solicitud, s.fecha_revision, s.fecha_activacion, "
          + "s.reniec_nombres, s.reniec_coincide, s.reniec_fecha, "
          + "rv.nombre_completo AS revisor, ct.numero_cuenta, "
          + "c.id_usuario, c.dni, c.nombres, c.apellidos, c.email, c.telefono, c.direccion, c.fecha_registro, "
          + "u.username "
          + "FROM solicitud_apertura s "
          + "JOIN cliente c ON c.id_cliente = s.id_cliente "
          + "LEFT JOIN usuario u ON u.id_usuario = c.id_usuario "
          + "LEFT JOIN usuario rv ON rv.id_usuario = s.id_revisor "
          + "LEFT JOIN cuenta ct ON ct.id_cuenta = s.id_cuenta ";

    private static final String CONDICIONES =
            "WHERE (CAST(? AS VARCHAR) IS NULL OR s.estado = CAST(? AS VARCHAR)) "
          + "AND (CAST(? AS VARCHAR) IS NULL OR LOWER(c.nombres || ' ' || c.apellidos) LIKE CAST(? AS VARCHAR) "
          + "OR c.dni LIKE CAST(? AS VARCHAR) OR LOWER(s.codigo) LIKE CAST(? AS VARCHAR)) ";

    @Override
    public void insertar(Connection conn, Solicitud s) {
        try {
            int id;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT nextval(pg_get_serial_sequence('solicitud_apertura', 'id_solicitud'))");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                id = rs.getInt(1);
            }
            LocalDateTime ahora = Reloj.ahora();
            String codigo = String.format("SOL-%d-%06d", ahora.getYear(), id);
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO solicitud_apertura (id_solicitud, codigo, id_cliente, tipo_cuenta, estado, fecha_solicitud) "
                  + "VALUES (?,?,?,?,?,?)")) {
                ps.setInt(1, id);
                ps.setString(2, codigo);
                ps.setInt(3, s.getIdCliente());
                ps.setString(4, s.getTipoCuenta());
                ps.setString(5, Solicitud.PENDIENTE);
                ps.setTimestamp(6, Timestamp.valueOf(ahora));
                ps.executeUpdate();
            }
            s.setIdSolicitud(id);
            s.setCodigo(codigo);
            s.setEstado(Solicitud.PENDIENTE);
            s.setFechaSolicitud(ahora);
        } catch (SQLException e) {
            throw new DAOException("Error al registrar la solicitud", e);
        }
    }

    @Override
    public Optional<Solicitud> buscarPorId(int idSolicitud) {
        try {
            return buscarUno(conexion(), SELECT + "WHERE s.id_solicitud = ?", ps -> ps.setInt(1, idSolicitud));
        } catch (SQLException e) {
            throw new DAOException("Error al buscar la solicitud", e);
        }
    }

    @Override
    public Optional<Solicitud> buscarPorIdBloqueando(Connection conn, int idSolicitud) {
        try {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id_solicitud FROM solicitud_apertura WHERE id_solicitud = ? FOR UPDATE")) {
                ps.setInt(1, idSolicitud);
                ps.executeQuery().close();
            }
            return buscarUno(conn, SELECT + "WHERE s.id_solicitud = ?", ps -> ps.setInt(1, idSolicitud));
        } catch (SQLException e) {
            throw new DAOException("Error al bloquear la solicitud", e);
        }
    }

    @Override
    public Optional<Solicitud> buscarPorCodigo(String codigo) {
        try {
            return buscarUno(conexion(), SELECT + "WHERE UPPER(s.codigo) = UPPER(?)", ps -> ps.setString(1, codigo));
        } catch (SQLException e) {
            throw new DAOException("Error al buscar la solicitud", e);
        }
    }

    @Override
    public Optional<Solicitud> buscarUltimaDeCliente(int idCliente) {
        try {
            return buscarUno(conexion(), SELECT + "WHERE s.id_cliente = ? ORDER BY s.id_solicitud DESC LIMIT 1",
                    ps -> ps.setInt(1, idCliente));
        } catch (SQLException e) {
            throw new DAOException("Error al buscar la solicitud del cliente", e);
        }
    }

    @Override
    public List<Solicitud> buscar(Filtro filtro) {
        String sql = SELECT + CONDICIONES
                + "ORDER BY CASE s.estado WHEN 'PENDIENTE' THEN 0 WHEN 'APROBADA' THEN 1 ELSE 2 END, "
                + "s.fecha_solicitud DESC LIMIT ? OFFSET ?";
        List<Solicitud> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            int i = condiciones(ps, filtro);
            ps.setInt(i++, filtro.getTamano());
            ps.setInt(i, filtro.getOffset());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al listar solicitudes", e);
        }
        return lista;
    }

    @Override
    public int contar(Filtro filtro) {
        String sql = "SELECT COUNT(*) FROM solicitud_apertura s JOIN cliente c ON c.id_cliente = s.id_cliente "
                + CONDICIONES;
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            condiciones(ps, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar solicitudes", e);
        }
    }

    @Override
    public int contarPorEstado(String estado) {
        try (PreparedStatement ps = conexion().prepareStatement(
                "SELECT COUNT(*) FROM solicitud_apertura WHERE estado = ?")) {
            ps.setString(1, estado);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar solicitudes", e);
        }
    }

    @Override
    public List<ValorEtiqueta> conteoPorEstado() {
        String sql = "SELECT e.estado, COUNT(s.id_solicitud) FROM "
                   + "(VALUES ('PENDIENTE', 1), ('APROBADA', 2), ('ACTIVA', 3), ('RECHAZADA', 4)) AS e(estado, orden) "
                   + "LEFT JOIN solicitud_apertura s ON s.estado = e.estado GROUP BY e.estado, e.orden ORDER BY e.orden";
        List<ValorEtiqueta> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ValorEtiqueta(etiqueta(rs.getString(1)), BigDecimal.valueOf(rs.getLong(2))));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al agrupar solicitudes", e);
        }
        return lista;
    }

    @Override
    public void registrarRevision(Connection conn, int idSolicitud, String estado, String motivo, int idRevisor) {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE solicitud_apertura SET estado = ?, motivo = ?, id_revisor = ?, fecha_revision = ? "
              + "WHERE id_solicitud = ?")) {
            ps.setString(1, estado);
            ps.setString(2, motivo);
            ps.setInt(3, idRevisor);
            ps.setTimestamp(4, Timestamp.valueOf(Reloj.ahora()));
            ps.setInt(5, idSolicitud);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al registrar la revisión", e);
        }
    }

    @Override
    public void registrarVerificacion(int idSolicitud, String nombresReniec, boolean coincide, int idUsuario) {
        try (PreparedStatement ps = conexion().prepareStatement(
                "UPDATE solicitud_apertura SET reniec_nombres = ?, reniec_coincide = ?, reniec_fecha = ?, "
              + "reniec_id_usuario = ? WHERE id_solicitud = ?")) {
            ps.setString(1, nombresReniec);
            ps.setBoolean(2, coincide);
            ps.setTimestamp(3, Timestamp.valueOf(Reloj.ahora()));
            ps.setInt(4, idUsuario);
            ps.setInt(5, idSolicitud);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al guardar la verificación RENIEC", e);
        }
    }

    @Override
    public void registrarActivacion(Connection conn, int idSolicitud, int idCuenta, int idRevisor) {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE solicitud_apertura SET estado = 'ACTIVA', id_cuenta = ?, id_revisor = ?, "
              + "fecha_activacion = ?, fecha_revision = COALESCE(fecha_revision, ?) WHERE id_solicitud = ?")) {
            Timestamp ahora = Timestamp.valueOf(Reloj.ahora());
            ps.setInt(1, idCuenta);
            ps.setInt(2, idRevisor);
            ps.setTimestamp(3, ahora);
            ps.setTimestamp(4, ahora);
            ps.setInt(5, idSolicitud);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al activar la solicitud", e);
        }
    }

    @FunctionalInterface
    private interface Parametros { void aplicar(PreparedStatement ps) throws SQLException; }

    private Connection conexion() throws SQLException {
        return ConexionBD.getInstancia().getConexion();
    }

    private int condiciones(PreparedStatement ps, Filtro filtro) throws SQLException {
        String estado = filtro.tieneTipo() ? filtro.getTipo() : null;
        String texto = filtro.tieneTexto() ? filtro.getTextoLike() : null;
        ps.setString(1, estado);
        ps.setString(2, estado);
        ps.setString(3, texto);
        ps.setString(4, texto);
        ps.setString(5, texto);
        ps.setString(6, texto);
        return 7;
    }

    private Optional<Solicitud> buscarUno(Connection conn, String sql, Parametros parametros) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            parametros.aplicar(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    private static String etiqueta(String estado) {
        switch (estado) {
            case "PENDIENTE": return "Pendientes";
            case "APROBADA": return "Aprobadas";
            case "ACTIVA": return "Activadas";
            default: return "Rechazadas";
        }
    }

    private static LocalDateTime fecha(ResultSet rs, String columna) throws SQLException {
        Timestamp t = rs.getTimestamp(columna);
        return t == null ? null : t.toLocalDateTime();
    }

    private Solicitud mapear(ResultSet rs) throws SQLException {
        Solicitud s = new Solicitud();
        s.setIdSolicitud(rs.getInt("id_solicitud"));
        s.setCodigo(rs.getString("codigo"));
        s.setIdCliente(rs.getInt("id_cliente"));
        s.setTipoCuenta(rs.getString("tipo_cuenta"));
        s.setEstado(rs.getString("estado"));
        s.setMotivo(rs.getString("motivo"));
        int revisor = rs.getInt("id_revisor");
        s.setIdRevisor(rs.wasNull() ? null : revisor);
        s.setRevisor(rs.getString("revisor"));
        int cuenta = rs.getInt("id_cuenta");
        s.setIdCuenta(rs.wasNull() ? null : cuenta);
        s.setNumeroCuenta(rs.getString("numero_cuenta"));
        s.setFechaSolicitud(fecha(rs, "fecha_solicitud"));
        s.setFechaRevision(fecha(rs, "fecha_revision"));
        s.setFechaActivacion(fecha(rs, "fecha_activacion"));
        s.setReniecNombres(rs.getString("reniec_nombres"));
        boolean coincide = rs.getBoolean("reniec_coincide");
        s.setReniecCoincide(rs.wasNull() ? null : coincide);
        s.setReniecFecha(fecha(rs, "reniec_fecha"));
        Cliente c = new Cliente(rs.getInt("id_usuario"), rs.getString("dni"), rs.getString("nombres"),
                rs.getString("apellidos"), rs.getString("email"), rs.getString("telefono"));
        c.setIdCliente(s.getIdCliente());
        c.setDireccion(rs.getString("direccion"));
        c.setFechaRegistro(fecha(rs, "fecha_registro"));
        c.setUsername(rs.getString("username"));
        s.setCliente(c);
        return s;
    }
}
