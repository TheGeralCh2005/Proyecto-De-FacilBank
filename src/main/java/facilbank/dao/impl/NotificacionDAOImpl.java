package facilbank.dao.impl;

import facilbank.dao.DAOException;
import facilbank.dao.NotificacionDAO;
import facilbank.model.Notificacion;
import facilbank.util.ConexionBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificacionDAOImpl implements NotificacionDAO {

    private static final String INSERT =
            "INSERT INTO notificacion (id_cliente, mensaje, tipo) VALUES (?, ?, ?)";
    private static final String SELECT =
            "SELECT id_notificacion, id_cliente, mensaje, tipo, leida, fecha FROM notificacion ";

    @Override
    public void insertar(Notificacion n) {
        try {
            insertarCon(ConexionBD.getInstancia().getConexion(), n);
        } catch (SQLException e) {
            throw new DAOException("Error al registrar la notificación", e);
        }
    }

    @Override
    public void insertar(Connection conn, Notificacion n) {
        try {
            insertarCon(conn, n);
        } catch (SQLException e) {
            throw new DAOException("Error al registrar la notificación", e);
        }
    }

    private void insertarCon(Connection conn, Notificacion n) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setInt(1, n.getIdCliente());
            ps.setString(2, n.getMensaje());
            ps.setString(3, n.getTipo());
            ps.executeUpdate();
        }
    }

    @Override
    public List<Notificacion> listarNoLeidas(int idCliente) {
        return consultar(SELECT + "WHERE id_cliente = ? AND leida = FALSE "
                + "ORDER BY fecha DESC, id_notificacion DESC LIMIT 6", idCliente, null);
    }

    @Override
    public List<Notificacion> listarTodas(int idCliente, int limite) {
        return consultar(SELECT + "WHERE id_cliente = ? ORDER BY fecha DESC, id_notificacion DESC LIMIT ?",
                idCliente, limite);
    }

    @Override
    public int contarNoLeidas(int idCliente) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("SELECT COUNT(*) FROM notificacion WHERE id_cliente = ? AND leida = FALSE")) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar notificaciones", e);
        }
    }

    @Override
    public void marcarLeidas(int idCliente) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("UPDATE notificacion SET leida = TRUE WHERE id_cliente = ? AND leida = FALSE")) {
            ps.setInt(1, idCliente);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al marcar notificaciones", e);
        }
    }

    private List<Notificacion> consultar(String sql, int idCliente, Integer limite) {
        List<Notificacion> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            if (limite != null) ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notificacion n = new Notificacion(rs.getInt("id_cliente"), rs.getString("mensaje"),
                            rs.getString("tipo"));
                    n.setIdNotificacion(rs.getInt("id_notificacion"));
                    n.setLeida(rs.getBoolean("leida"));
                    n.setFecha(rs.getTimestamp("fecha").toLocalDateTime());
                    lista.add(n);
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Error al listar notificaciones", e);
        }
        return lista;
    }
}
