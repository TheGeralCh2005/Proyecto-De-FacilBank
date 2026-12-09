package facilbank.dao.impl;

import facilbank.dao.DAOException;
import facilbank.dao.MovimientoDAO;
import facilbank.model.Filtro;
import facilbank.model.Movimiento;
import facilbank.model.SerieMensual;
import facilbank.model.ValorEtiqueta;
import facilbank.util.ConexionBD;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MovimientoDAOImpl implements MovimientoDAO {

    private static final String INSERT =
            "INSERT INTO movimiento (id_cuenta, tipo, monto, descripcion, saldo_posterior, "
          + "numero_comprobante, id_usuario_registra) VALUES (?,?,?,?,?,?,?)";

    private static final String SELECT =
            "SELECT m.id_movimiento, m.id_cuenta, c.numero_cuenta, m.tipo, m.monto, m.descripcion, "
          + "m.saldo_posterior, m.numero_comprobante, m.id_usuario_registra, m.fecha, "
          + "cl.id_cliente, cl.nombres || ' ' || cl.apellidos AS cliente_nombre, cl.dni, "
          + "u.username AS registrado_por "
          + "FROM movimiento m "
          + "JOIN cuenta c ON c.id_cuenta = m.id_cuenta "
          + "JOIN cliente cl ON cl.id_cliente = c.id_cliente "
          + "LEFT JOIN usuario u ON u.id_usuario = m.id_usuario_registra ";

    private static final String ES_INGRESO =
            "(m.tipo = 'DEPOSITO' OR m.descripcion LIKE 'Transferencia recibida%')";

    @Override
    public void insertar(Movimiento m) {
        try {
            insertarCon(ConexionBD.getInstancia().getConexion(), m);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar movimiento", e);
        }
    }

    @Override
    public void insertar(Connection conn, Movimiento m) {
        try {
            insertarCon(conn, m);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar movimiento", e);
        }
    }

    private void insertarCon(Connection conn, Movimiento m) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT, new String[]{"id_movimiento"})) {
            ps.setInt(1, m.getIdCuenta());
            ps.setString(2, m.getTipo());
            ps.setBigDecimal(3, m.getMonto());
            ps.setString(4, m.getDescripcion());
            ps.setBigDecimal(5, m.getSaldoPosterior());
            ps.setString(6, m.getNumeroComprobante());
            if (m.getIdUsuarioRegistra() == null) ps.setNull(7, Types.INTEGER);
            else ps.setInt(7, m.getIdUsuarioRegistra());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) m.setIdMovimiento(rs.getInt(1));
            }
        }
    }

    @Override
    public Optional<Movimiento> buscarPorId(int idMovimiento) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement(SELECT + "WHERE m.id_movimiento = ?")) {
            ps.setInt(1, idMovimiento);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar el movimiento", e);
        }
    }

    @Override
    public List<Movimiento> listarPorCuenta(int idCuenta) {
        return consultar(SELECT + "WHERE m.id_cuenta = ? ORDER BY m.fecha DESC, m.id_movimiento DESC LIMIT 50",
                List.of(idCuenta));
    }

    @Override
    public List<Movimiento> listarRecientesPorCliente(int idCliente, int limite) {
        return consultar(SELECT + "WHERE cl.id_cliente = ? ORDER BY m.fecha DESC, m.id_movimiento DESC LIMIT ?",
                List.of(idCliente, limite));
    }

    @Override
    public List<Movimiento> buscarPorCliente(int idCliente, Filtro filtro) {
        List<Object> parametros = new ArrayList<>();
        parametros.add(idCliente);
        String where = condiciones(filtro, parametros);
        parametros.add(filtro.getTamano());
        parametros.add(filtro.getOffset());
        return consultar(SELECT + "WHERE cl.id_cliente = ? " + where
                + "ORDER BY m.fecha DESC, m.id_movimiento DESC LIMIT ? OFFSET ?", parametros);
    }

    @Override
    public int contarPorCliente(int idCliente, Filtro filtro) {
        List<Object> parametros = new ArrayList<>();
        parametros.add(idCliente);
        String where = condiciones(filtro, parametros);
        return contar("SELECT COUNT(*) FROM movimiento m "
                + "JOIN cuenta c ON c.id_cuenta = m.id_cuenta "
                + "JOIN cliente cl ON cl.id_cliente = c.id_cliente "
                + "WHERE cl.id_cliente = ? " + where, parametros);
    }

    @Override
    public List<Movimiento> buscarGlobal(Filtro filtro) {
        List<Object> parametros = new ArrayList<>();
        String where = condiciones(filtro, parametros);
        parametros.add(filtro.getTamano());
        parametros.add(filtro.getOffset());
        return consultar(SELECT + "WHERE 1 = 1 " + where
                + "ORDER BY m.fecha DESC, m.id_movimiento DESC LIMIT ? OFFSET ?", parametros);
    }

    @Override
    public int contarGlobal(Filtro filtro) {
        List<Object> parametros = new ArrayList<>();
        String where = condiciones(filtro, parametros);
        return contar("SELECT COUNT(*) FROM movimiento m "
                + "JOIN cuenta c ON c.id_cuenta = m.id_cuenta "
                + "JOIN cliente cl ON cl.id_cliente = c.id_cliente "
                + "WHERE 1 = 1 " + where, parametros);
    }

    @Override
    public List<Movimiento> listarDelDiaPorUsuario(int idUsuario) {
        return consultar(SELECT + "WHERE m.id_usuario_registra = ? AND m.fecha::date = CURRENT_DATE "
                + "ORDER BY m.fecha DESC, m.id_movimiento DESC", List.of(idUsuario));
    }

    @Override
    public List<SerieMensual> serieMensualPorCliente(int idCliente, int meses) {
        return serie(serieSql(true), List.of(meses - 1, idCliente));
    }

    @Override
    public List<SerieMensual> serieMensualGlobal(int meses) {
        return serie(serieSql(false), List.of(meses - 1));
    }

    private String serieSql(boolean porCliente) {
        return "WITH meses AS ("
             + "  SELECT date_trunc('month', CURRENT_DATE) - (n || ' month')::interval AS mes"
             + "  FROM generate_series(?, 0, -1) AS n"
             + "), datos AS ("
             + "  SELECT m.fecha, m.monto, c.id_cliente, " + ES_INGRESO + " AS ingreso"
             + "  FROM movimiento m JOIN cuenta c ON c.id_cuenta = m.id_cuenta"
             + ") "
             + "SELECT TO_CHAR(ms.mes, 'MM/YYYY') AS etiqueta, "
             + "COALESCE(SUM(CASE WHEN d.ingreso THEN d.monto ELSE 0 END), 0) AS ingresos, "
             + "COALESCE(SUM(CASE WHEN d.ingreso THEN 0 ELSE d.monto END), 0) AS egresos "
             + "FROM meses ms LEFT JOIN datos d ON date_trunc('month', d.fecha) = ms.mes "
             + (porCliente ? "AND d.id_cliente = ? " : "")
             + "GROUP BY ms.mes ORDER BY ms.mes";
    }

    private List<SerieMensual> serie(String sql, List<Object> parametros) {
        List<SerieMensual> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new SerieMensual(rs.getString("etiqueta"),
                            rs.getBigDecimal("ingresos"), rs.getBigDecimal("egresos")));
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Error al calcular la serie mensual", e);
        }
        return lista;
    }

    @Override
    public List<ValorEtiqueta> totalesPorTipo(Integer idCliente, int dias) {
        StringBuilder sql = new StringBuilder(
                "SELECT m.tipo, COALESCE(SUM(m.monto), 0) AS total FROM movimiento m "
              + "JOIN cuenta c ON c.id_cuenta = m.id_cuenta "
              + "WHERE m.fecha >= CURRENT_DATE - (? * INTERVAL '1 day') ");
        List<Object> parametros = new ArrayList<>();
        parametros.add(dias);
        if (idCliente != null) {
            sql.append("AND c.id_cliente = ? ");
            parametros.add(idCliente);
        }
        sql.append("GROUP BY m.tipo ORDER BY total DESC");

        List<ValorEtiqueta> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql.toString())) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ValorEtiqueta(etiquetaTipo(rs.getString("tipo")), rs.getBigDecimal("total")));
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Error al calcular los totales por tipo", e);
        }
        return lista;
    }

    @Override
    public BigDecimal totalDelDia(String tipo, Integer idUsuario) {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(monto), 0) FROM movimiento WHERE fecha::date = CURRENT_DATE AND tipo = ? ");
        List<Object> parametros = new ArrayList<>();
        parametros.add(tipo);
        if (idUsuario != null) {
            sql.append("AND id_usuario_registra = ? ");
            parametros.add(idUsuario);
        }
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql.toString())) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al calcular el total del día", e);
        }
    }

    @Override
    public int contarDelDia(Integer idUsuario) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM movimiento WHERE fecha::date = CURRENT_DATE ");
        List<Object> parametros = new ArrayList<>();
        if (idUsuario != null) {
            sql.append("AND id_usuario_registra = ? ");
            parametros.add(idUsuario);
        }
        return contar(sql.toString(), parametros);
    }

    @Override
    public String siguienteComprobante() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(numero_comprobante FROM 3) AS INTEGER)), 0) + 1 "
                   + "FROM movimiento WHERE numero_comprobante ~ '^C-[0-9]+$'";
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int siguiente = rs.next() ? rs.getInt(1) : 1;
            return String.format("C-%06d", siguiente);
        } catch (SQLException e) {
            throw new DAOException("Error al generar el comprobante", e);
        }
    }

    private String condiciones(Filtro filtro, List<Object> parametros) {
        StringBuilder where = new StringBuilder();
        if (filtro.tieneTipo()) {
            where.append("AND m.tipo = ? ");
            parametros.add(filtro.getTipo());
        }
        if (filtro.tieneCuenta()) {
            where.append("AND c.numero_cuenta = ? ");
            parametros.add(filtro.getCuenta());
        }
        if (filtro.getIdCliente() != null) {
            where.append("AND cl.id_cliente = ? ");
            parametros.add(filtro.getIdCliente());
        }
        if (filtro.getDesde() != null) {
            where.append("AND m.fecha >= ? ");
            parametros.add(Timestamp.valueOf(filtro.getDesde().atStartOfDay()));
        }
        if (filtro.getHasta() != null) {
            where.append("AND m.fecha < ? ");
            parametros.add(Timestamp.valueOf(filtro.getHasta().plusDays(1).atStartOfDay()));
        }
        if (filtro.getMontoMinimo() != null) {
            where.append("AND m.monto >= ? ");
            parametros.add(filtro.getMontoMinimo());
        }
        if (filtro.getMontoMaximo() != null) {
            where.append("AND m.monto <= ? ");
            parametros.add(filtro.getMontoMaximo());
        }
        if (filtro.tieneTexto()) {
            where.append("AND (LOWER(m.descripcion) LIKE ? OR LOWER(cl.nombres || ' ' || cl.apellidos) LIKE ? "
                    + "OR c.numero_cuenta LIKE ? OR LOWER(COALESCE(m.numero_comprobante, '')) LIKE ?) ");
            parametros.add(filtro.getTextoLike());
            parametros.add(filtro.getTextoLike());
            parametros.add(filtro.getTextoLike());
            parametros.add(filtro.getTextoLike());
        }
        return where.toString();
    }

    private List<Movimiento> consultar(String sql, List<Object> parametros) {
        List<Movimiento> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al consultar movimientos", e);
        }
        return lista;
    }

    private int contar(String sql, List<Object> parametros) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar movimientos", e);
        }
    }

    private void aplicar(PreparedStatement ps, List<Object> parametros) throws SQLException {
        for (int i = 0; i < parametros.size(); i++) {
            ps.setObject(i + 1, parametros.get(i));
        }
    }

    private String etiquetaTipo(String tipo) {
        switch (tipo) {
            case "DEPOSITO": return "Depósitos";
            case "RETIRO": return "Retiros";
            case "TRANSFERENCIA": return "Transferencias";
            case "PAGO_SERVICIO": return "Pagos de servicio";
            default: return tipo;
        }
    }

    private Movimiento mapear(ResultSet rs) throws SQLException {
        Movimiento m = new Movimiento(rs.getInt("id_cuenta"), rs.getString("tipo"),
                rs.getBigDecimal("monto"), rs.getString("descripcion"));
        m.setIdMovimiento(rs.getInt("id_movimiento"));
        m.setNumeroCuenta(rs.getString("numero_cuenta"));
        m.setSaldoPosterior(rs.getBigDecimal("saldo_posterior"));
        m.setNumeroComprobante(rs.getString("numero_comprobante"));
        int registra = rs.getInt("id_usuario_registra");
        m.setIdUsuarioRegistra(rs.wasNull() ? null : registra);
        m.setFecha(rs.getTimestamp("fecha").toLocalDateTime());
        m.setClienteNombre(rs.getString("cliente_nombre"));
        m.setClienteDni(rs.getString("dni"));
        m.setRegistradoPor(rs.getString("registrado_por"));
        return m;
    }
}
