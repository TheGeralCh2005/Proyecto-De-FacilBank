package facilbank.dao.impl;

import facilbank.dao.BitacoraDAO;
import facilbank.dao.DAOException;
import facilbank.model.Bitacora;
import facilbank.model.Filtro;
import facilbank.model.ValorEtiqueta;
import facilbank.util.ConexionBD;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BitacoraDAOImpl implements BitacoraDAO {

    private static final String INSERT =
            "INSERT INTO bitacora (id_usuario, accion, detalle, nivel, ip) VALUES (?, ?, ?, ?, ?)";
    private static final String CONDICIONES =
            "WHERE (CAST(? AS VARCHAR) IS NULL OR b.nivel = ?) "
          + "AND (CAST(? AS TIMESTAMP) IS NULL OR b.fecha >= ?) "
          + "AND (CAST(? AS TIMESTAMP) IS NULL OR b.fecha < ?) "
          + "AND (CAST(? AS VARCHAR) IS NULL OR LOWER(b.accion) LIKE ? "
          + "OR LOWER(COALESCE(b.detalle, '')) LIKE ? OR LOWER(COALESCE(u.username, '')) LIKE ?) ";
    private static final String BUSCAR =
            "SELECT b.id_bitacora, b.id_usuario, b.accion, b.detalle, b.nivel, b.ip, b.fecha, "
          + "u.username, r.nombre AS rol FROM bitacora b "
          + "LEFT JOIN usuario u ON u.id_usuario = b.id_usuario "
          + "LEFT JOIN rol r ON r.id_rol = u.id_rol "
          + CONDICIONES + "ORDER BY b.fecha DESC, b.id_bitacora DESC LIMIT ? OFFSET ?";
    private static final String CONTAR =
            "SELECT COUNT(*) FROM bitacora b LEFT JOIN usuario u ON u.id_usuario = b.id_usuario " + CONDICIONES;
    private static final String SELECT =
            "SELECT b.id_bitacora, b.id_usuario, b.accion, b.detalle, b.nivel, b.ip, b.fecha, "
          + "u.username, r.nombre AS rol FROM bitacora b "
          + "LEFT JOIN usuario u ON u.id_usuario = b.id_usuario "
          + "LEFT JOIN rol r ON r.id_rol = u.id_rol ";
    private static final String RECIENTES = SELECT + "ORDER BY b.fecha DESC, b.id_bitacora DESC LIMIT ?";

    @Override
    public void insertar(Integer idUsuario, String accion, String detalle, String nivel, String ip) {
        try {
            insertarCon(ConexionBD.getInstancia().getConexion(), idUsuario, accion, detalle, nivel, ip);
        } catch (SQLException e) {
            throw new DAOException("Error al registrar en la bitácora", e);
        }
    }

    @Override
    public void insertar(Connection conn, Integer idUsuario, String accion, String detalle,
                         String nivel, String ip) {
        try {
            insertarCon(conn, idUsuario, accion, detalle, nivel, ip);
        } catch (SQLException e) {
            throw new DAOException("Error al registrar en la bitácora", e);
        }
    }

    private void insertarCon(Connection conn, Integer idUsuario, String accion, String detalle,
                             String nivel, String ip) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            if (idUsuario == null) ps.setNull(1, Types.INTEGER); else ps.setInt(1, idUsuario);
            ps.setString(2, recortar(accion, 100));
            ps.setString(3, recortar(detalle, 300));
            ps.setString(4, nivel == null ? "INFO" : nivel);
            ps.setString(5, recortar(ip, 45));
            ps.executeUpdate();
        }
    }

    @Override
    public List<Bitacora> buscar(Filtro filtro) {
        List<Bitacora> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(BUSCAR)) {
            int siguiente = aplicarFiltro(ps, filtro);
            ps.setInt(siguiente, filtro.getTamano());
            ps.setInt(siguiente + 1, filtro.getOffset());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al consultar la bitácora", e);
        }
        return lista;
    }

    @Override
    public int contar(Filtro filtro) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(CONTAR)) {
            aplicarFiltro(ps, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar los registros de la bitácora", e);
        }
    }

    private int aplicarFiltro(PreparedStatement ps, Filtro filtro) throws SQLException {
        String nivel = filtro.tieneNivel() ? filtro.getNivel() : null;
        Timestamp desde = filtro.getDesde() == null ? null : Timestamp.valueOf(filtro.getDesde().atStartOfDay());
        Timestamp hasta = filtro.getHasta() == null ? null
                : Timestamp.valueOf(filtro.getHasta().plusDays(1).atStartOfDay());
        String texto = filtro.tieneTexto() ? filtro.getTextoLike() : null;
        int i = 1;
        i = parTexto(ps, i, nivel);
        i = parFecha(ps, i, desde);
        i = parFecha(ps, i, hasta);
        ps.setString(i, texto);
        ps.setString(i + 1, texto);
        ps.setString(i + 2, texto);
        ps.setString(i + 3, texto);
        return i + 4;
    }

    private int parTexto(PreparedStatement ps, int i, String valor) throws SQLException {
        ps.setString(i, valor);
        ps.setString(i + 1, valor);
        return i + 2;
    }

    private int parFecha(PreparedStatement ps, int i, Timestamp valor) throws SQLException {
        ps.setTimestamp(i, valor);
        ps.setTimestamp(i + 1, valor);
        return i + 2;
    }

    @Override
    public List<Bitacora> listarRecientes(int limite) {
        return consultar(RECIENTES, List.of(limite));
    }

    @Override
    public List<ValorEtiqueta> conteoPorNivel(int dias) {
        String sql = "SELECT nivel, COUNT(*) AS total FROM bitacora "
                   + "WHERE fecha >= CURRENT_DATE - (? * INTERVAL '1 day') GROUP BY nivel ORDER BY nivel";
        List<ValorEtiqueta> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            ps.setInt(1, dias);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ValorEtiqueta(rs.getString("nivel"), BigDecimal.valueOf(rs.getLong("total"))));
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Error al agrupar la bitácora", e);
        }
        return lista;
    }

    @Override
    public int contarDelDia() {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("SELECT COUNT(*) FROM bitacora WHERE fecha::date = CURRENT_DATE");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DAOException("Error al contar la bitácora del día", e);
        }
    }

    private List<Bitacora> consultar(String sql, List<Object> parametros) {
        List<Bitacora> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al consultar la bitácora", e);
        }
        return lista;
    }

    private void aplicar(PreparedStatement ps, List<Object> parametros) throws SQLException {
        for (int i = 0; i < parametros.size(); i++) {
            ps.setObject(i + 1, parametros.get(i));
        }
    }

    private String recortar(String texto, int maximo) {
        if (texto == null) return null;
        return texto.length() > maximo ? texto.substring(0, maximo) : texto;
    }

    private Bitacora mapear(ResultSet rs) throws SQLException {
        Bitacora b = new Bitacora();
        b.setIdBitacora(rs.getInt("id_bitacora"));
        int idUsuario = rs.getInt("id_usuario");
        b.setIdUsuario(rs.wasNull() ? null : idUsuario);
        b.setUsuario(rs.getString("username"));
        b.setRol(rs.getString("rol"));
        b.setAccion(rs.getString("accion"));
        b.setDetalle(rs.getString("detalle"));
        b.setNivel(rs.getString("nivel"));
        b.setIp(rs.getString("ip"));
        b.setFecha(rs.getTimestamp("fecha").toLocalDateTime());
        return b;
    }
}
