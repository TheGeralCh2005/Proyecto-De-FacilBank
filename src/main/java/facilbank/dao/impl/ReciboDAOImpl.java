package facilbank.dao.impl;

import facilbank.dao.DAOException;
import facilbank.dao.ReciboDAO;
import facilbank.model.Recibo;
import facilbank.util.ConexionBD;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReciboDAOImpl implements ReciboDAO {

    private static final String SELECT =
            "SELECT id_recibo, servicio, empresa, codigo_suministro, titular, periodo, consumo, monto, "
          + "fecha_emision, fecha_vencimiento, estado, id_movimiento, fecha_pago FROM recibo ";

    @Override
    public List<Recibo> listar(String servicio, String codigo) {
        List<Recibo> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(
                SELECT + "WHERE servicio = ? AND codigo_suministro = ? ORDER BY periodo DESC")) {
            ps.setString(1, servicio);
            ps.setString(2, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al consultar los recibos", e);
        }
        return lista;
    }

    @Override
    public boolean existe(String servicio, String codigo, String periodo) {
        try (PreparedStatement ps = conexion().prepareStatement(
                "SELECT 1 FROM recibo WHERE servicio = ? AND codigo_suministro = ? AND periodo = ?")) {
            ps.setString(1, servicio);
            ps.setString(2, codigo);
            ps.setString(3, periodo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al verificar el recibo", e);
        }
    }

    @Override
    public void insertar(Recibo r) {
        String sql = "INSERT INTO recibo (servicio, empresa, codigo_suministro, titular, periodo, consumo, monto, "
                   + "fecha_emision, fecha_vencimiento) VALUES (?,?,?,?,?,?,?,?,?) "
                   + "ON CONFLICT (servicio, codigo_suministro, periodo) DO NOTHING";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setString(1, r.getServicio());
            ps.setString(2, r.getEmpresa());
            ps.setString(3, r.getCodigoSuministro());
            ps.setString(4, r.getTitular());
            ps.setString(5, r.getPeriodo());
            ps.setString(6, r.getConsumo());
            ps.setBigDecimal(7, r.getMonto());
            ps.setDate(8, Date.valueOf(r.getFechaEmision()));
            ps.setDate(9, Date.valueOf(r.getFechaVencimiento()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al registrar el recibo", e);
        }
    }

    @Override
    public List<Recibo> pendientesBloqueando(Connection conn, String servicio, String codigo) {
        List<Recibo> lista = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT
                + "WHERE servicio = ? AND codigo_suministro = ? AND estado = 'PENDIENTE' ORDER BY periodo FOR UPDATE")) {
            ps.setString(1, servicio);
            ps.setString(2, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al reservar los recibos", e);
        }
        return lista;
    }

    @Override
    public void marcarPagado(Connection conn, int idRecibo, int idMovimiento, LocalDateTime fecha) {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE recibo SET estado = 'PAGADO', id_movimiento = ?, fecha_pago = ? WHERE id_recibo = ?")) {
            ps.setInt(1, idMovimiento);
            ps.setTimestamp(2, Timestamp.valueOf(fecha));
            ps.setInt(3, idRecibo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al marcar el recibo como pagado", e);
        }
    }

    @Override
    public List<Recibo> frecuentes(int idCliente, int limite) {
        String sql = "SELECT * FROM (SELECT DISTINCT ON (r.servicio, r.codigo_suministro) r.id_recibo, r.servicio, "
                   + "r.empresa, r.codigo_suministro, r.titular, r.periodo, r.consumo, r.monto, r.fecha_emision, "
                   + "r.fecha_vencimiento, r.estado, r.id_movimiento, r.fecha_pago FROM recibo r "
                   + "JOIN movimiento m ON m.id_movimiento = r.id_movimiento "
                   + "JOIN cuenta c ON c.id_cuenta = m.id_cuenta WHERE c.id_cliente = ? "
                   + "ORDER BY r.servicio, r.codigo_suministro, r.fecha_pago DESC) t "
                   + "ORDER BY t.fecha_pago DESC LIMIT ?";
        List<Recibo> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al listar los suministros frecuentes", e);
        }
        return lista;
    }

    private Connection conexion() throws SQLException {
        return ConexionBD.getInstancia().getConexion();
    }

    private Recibo mapear(ResultSet rs) throws SQLException {
        Recibo r = new Recibo();
        r.setIdRecibo(rs.getInt("id_recibo"));
        r.setServicio(rs.getString("servicio"));
        r.setEmpresa(rs.getString("empresa"));
        r.setCodigoSuministro(rs.getString("codigo_suministro"));
        r.setTitular(rs.getString("titular"));
        r.setPeriodo(rs.getString("periodo"));
        r.setConsumo(rs.getString("consumo"));
        r.setMonto(rs.getBigDecimal("monto"));
        r.setFechaEmision(rs.getDate("fecha_emision").toLocalDate());
        r.setFechaVencimiento(rs.getDate("fecha_vencimiento").toLocalDate());
        r.setEstado(rs.getString("estado"));
        int mov = rs.getInt("id_movimiento");
        r.setIdMovimiento(rs.wasNull() ? null : mov);
        Timestamp pago = rs.getTimestamp("fecha_pago");
        r.setFechaPago(pago == null ? null : pago.toLocalDateTime());
        return r;
    }
}
