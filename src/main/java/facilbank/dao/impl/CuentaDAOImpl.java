package facilbank.dao.impl;

import facilbank.dao.CuentaDAO;
import facilbank.dao.DAOException;
import facilbank.model.Cuenta;
import facilbank.model.Filtro;
import facilbank.model.ValorEtiqueta;
import facilbank.util.ConexionBD;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CuentaDAOImpl implements CuentaDAO {

    private static final String SELECT_CUENTA =
            "SELECT id_cuenta, id_cliente, numero_cuenta, tipo, saldo, estado FROM cuenta ";
    private static final String INSERT =
            "INSERT INTO cuenta (id_cliente, numero_cuenta, tipo, saldo, estado) VALUES (?,?,?,?,?)";

    @Override
    public void insertar(Cuenta c) {
        try {
            insertarCon(ConexionBD.getInstancia().getConexion(), c);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar cuenta", e);
        }
    }

    @Override
    public void insertar(Connection conn, Cuenta c) {
        try {
            insertarCon(conn, c);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar cuenta", e);
        }
    }

    private void insertarCon(Connection conn, Cuenta c) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT, new String[]{"id_cuenta"})) {
            ps.setInt(1, c.getIdCliente());
            ps.setString(2, c.getNumeroCuenta());
            ps.setString(3, c.getTipo());
            ps.setBigDecimal(4, c.getSaldo());
            ps.setString(5, c.getEstado());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) c.setIdCuenta(rs.getInt(1));
            }
        }
    }

    @Override
    public List<Cuenta> listarPorCliente(int idCliente) {
        String sql = SELECT_CUENTA + "WHERE id_cliente = ? ORDER BY id_cuenta";
        List<Cuenta> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al listar cuentas", e);
        }
        return lista;
    }

    @Override
    public Optional<Cuenta> buscarPorNumero(String numeroCuenta) {
        String sql = SELECT_CUENTA + "WHERE numero_cuenta = ?";
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            ps.setString(1, numeroCuenta);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar cuenta", e);
        }
    }

    @Override
    public Optional<Cuenta> buscarPorNumeroBloqueando(Connection conn, String numeroCuenta) {
        String sql = SELECT_CUENTA + "WHERE numero_cuenta = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, numeroCuenta);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al bloquear cuenta", e);
        }
    }

    @Override
    public void actualizarSaldo(Connection conn, int idCuenta, BigDecimal nuevoSaldo) {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE cuenta SET saldo = ? WHERE id_cuenta = ?")) {
            ps.setBigDecimal(1, nuevoSaldo);
            ps.setInt(2, idCuenta);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al actualizar saldo", e);
        }
    }

    @Override
    public void actualizarEstado(int idCuenta, String estado) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("UPDATE cuenta SET estado = ? WHERE id_cuenta = ?")) {
            ps.setString(1, estado);
            ps.setInt(2, idCuenta);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al actualizar el estado de la cuenta", e);
        }
    }

    private static final String SIGUIENTE =
            "SELECT COALESCE(MAX(CAST(SUBSTRING(numero_cuenta FROM 5) AS INTEGER)), 0) + 1 FROM cuenta";

    private static final String SELECT_GLOBAL =
            "SELECT ct.id_cuenta, ct.id_cliente, ct.numero_cuenta, ct.tipo, ct.saldo, ct.estado, ct.fecha_apertura, "
          + "c.nombres || ' ' || c.apellidos AS cliente_nombre, c.dni FROM cuenta ct "
          + "JOIN cliente c ON c.id_cliente = ct.id_cliente ";

    private static final String CONDICIONES_GLOBAL =
            "WHERE (CAST(? AS VARCHAR) IS NULL OR LOWER(c.nombres || ' ' || c.apellidos) LIKE CAST(? AS VARCHAR) "
          + "OR c.dni LIKE CAST(? AS VARCHAR) OR ct.numero_cuenta LIKE CAST(? AS VARCHAR)) "
          + "AND (CAST(? AS VARCHAR) IS NULL OR ct.tipo = CAST(? AS VARCHAR)) "
          + "AND (CAST(? AS VARCHAR) IS NULL OR ct.estado = CAST(? AS VARCHAR)) "
          + "AND (CAST(? AS INTEGER) IS NULL OR ct.id_cliente = CAST(? AS INTEGER)) ";

    @Override
    public String siguienteNumeroCuenta() {
        try {
            return siguienteNumeroCuenta(ConexionBD.getInstancia().getConexion());
        } catch (SQLException e) {
            throw new DAOException("Error al generar el número de cuenta", e);
        }
    }

    @Override
    public String siguienteNumeroCuenta(Connection conn) {
        try (PreparedStatement ps = conn.prepareStatement(SIGUIENTE);
             ResultSet rs = ps.executeQuery()) {
            int siguiente = rs.next() ? rs.getInt(1) : 1;
            return String.format("001-%07d", siguiente);
        } catch (SQLException e) {
            throw new DAOException("Error al generar el número de cuenta", e);
        }
    }

    @Override
    public List<Cuenta> buscarGlobal(Filtro filtro) {
        String sql = SELECT_GLOBAL + CONDICIONES_GLOBAL + "ORDER BY ct.id_cuenta DESC LIMIT ? OFFSET ?";
        List<Cuenta> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            int i = condiciones(ps, filtro);
            ps.setInt(i++, filtro.getTamano());
            ps.setInt(i, filtro.getOffset());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Cuenta c = mapear(rs);
                    c.setClienteNombre(rs.getString("cliente_nombre"));
                    c.setClienteDni(rs.getString("dni"));
                    Timestamp apertura = rs.getTimestamp("fecha_apertura");
                    c.setFechaApertura(apertura == null ? null : apertura.toLocalDateTime());
                    lista.add(c);
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar cuentas", e);
        }
        return lista;
    }

    @Override
    public int contarGlobal(Filtro filtro) {
        String sql = "SELECT COUNT(*) FROM cuenta ct JOIN cliente c ON c.id_cliente = ct.id_cliente " + CONDICIONES_GLOBAL;
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            condiciones(ps, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar cuentas", e);
        }
    }

    private int condiciones(PreparedStatement ps, Filtro filtro) throws SQLException {
        String texto = filtro.tieneTexto() ? filtro.getTextoLike() : null;
        String tipo = filtro.tieneTipo() ? filtro.getTipo() : null;
        String estado = filtro.tieneNivel() ? filtro.getNivel() : null;
        for (int i = 1; i <= 4; i++) ps.setString(i, texto);
        ps.setString(5, tipo);
        ps.setString(6, tipo);
        ps.setString(7, estado);
        ps.setString(8, estado);
        ps.setObject(9, filtro.getIdCliente(), java.sql.Types.INTEGER);
        ps.setObject(10, filtro.getIdCliente(), java.sql.Types.INTEGER);
        return 11;
    }

    @Override
    public List<ValorEtiqueta> conteoPorTipo() {
        String sql = "SELECT CASE tipo WHEN 'AHORRO' THEN 'Ahorro' ELSE 'Corriente' END, COUNT(*) "
                   + "FROM cuenta WHERE estado <> 'CERRADA' GROUP BY tipo ORDER BY tipo";
        List<ValorEtiqueta> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(new ValorEtiqueta(rs.getString(1), BigDecimal.valueOf(rs.getLong(2))));
        } catch (SQLException e) {
            throw new DAOException("Error al agrupar cuentas", e);
        }
        return lista;
    }

    @Override
    public int contarActivas() {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("SELECT COUNT(*) FROM cuenta WHERE estado = 'ACTIVA'");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DAOException("Error al contar cuentas", e);
        }
    }

    @Override
    public BigDecimal saldoTotalBanco() {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("SELECT COALESCE(SUM(saldo), 0) FROM cuenta");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        } catch (SQLException e) {
            throw new DAOException("Error al calcular el saldo total", e);
        }
    }

    private Cuenta mapear(ResultSet rs) throws SQLException {
        Cuenta c = new Cuenta(rs.getInt("id_cliente"), rs.getString("numero_cuenta"), rs.getString("tipo"));
        c.setIdCuenta(rs.getInt("id_cuenta"));
        c.setSaldo(rs.getBigDecimal("saldo"));
        c.setEstado(rs.getString("estado"));
        return c;
    }
}
