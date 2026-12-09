package facilbank.dao.impl;

import facilbank.dao.ClienteDAO;
import facilbank.dao.DAOException;
import facilbank.model.Cliente;
import facilbank.model.Filtro;
import facilbank.model.ValorEtiqueta;
import facilbank.util.ConexionBD;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ClienteDAOImpl implements ClienteDAO {

    private static final String SELECT =
            "SELECT c.id_cliente, c.id_usuario, c.dni, c.nombres, c.apellidos, c.email, c.telefono, "
          + "c.direccion, c.fecha_registro, u.username, "
          + "(SELECT COUNT(*) FROM cuenta ct WHERE ct.id_cliente = c.id_cliente) AS total_cuentas, "
          + "COALESCE((SELECT SUM(ct.saldo) FROM cuenta ct WHERE ct.id_cliente = c.id_cliente), 0) AS saldo_total "
          + "FROM cliente c LEFT JOIN usuario u ON u.id_usuario = c.id_usuario ";

    private static final String INSERT =
            "INSERT INTO cliente (id_usuario, dni, nombres, apellidos, email, telefono, direccion) VALUES (?,?,?,?,?,?,?)";

    @Override
    public void insertar(Cliente c) {
        try {
            insertarCon(ConexionBD.getInstancia().getConexion(), c);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar cliente", e);
        }
    }

    @Override
    public void insertar(Connection conn, Cliente c) {
        try {
            insertarCon(conn, c);
        } catch (SQLException e) {
            throw new DAOException("Error al insertar cliente", e);
        }
    }

    private void insertarCon(Connection conn, Cliente c) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT, new String[]{"id_cliente"})) {
            ps.setInt(1, c.getIdUsuario());
            ps.setString(2, c.getDni());
            ps.setString(3, c.getNombres());
            ps.setString(4, c.getApellidos());
            ps.setString(5, c.getEmail());
            ps.setString(6, c.getTelefono());
            ps.setString(7, c.getDireccion());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) c.setIdCliente(rs.getInt(1));
            }
        }
    }

    @Override
    public boolean existeEmail(String email, int idClienteExcluido) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(
                "SELECT 1 FROM cliente WHERE LOWER(email) = LOWER(?) AND id_cliente <> ?")) {
            ps.setString(1, email);
            ps.setInt(2, idClienteExcluido);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al verificar el correo", e);
        }
    }

    @Override
    public void actualizarContacto(int idCliente, String email, String telefono, String direccion) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(
                "UPDATE cliente SET email = ?, telefono = ?, direccion = ? WHERE id_cliente = ?")) {
            ps.setString(1, email);
            ps.setString(2, telefono);
            ps.setString(3, direccion);
            ps.setInt(4, idCliente);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al actualizar los datos de contacto", e);
        }
    }

    @Override
    public List<ValorEtiqueta> nuevosPorMes(int meses) {
        String sql = "SELECT TO_CHAR(m.mes, 'MM/YYYY'), COUNT(c.id_cliente) FROM "
                   + "generate_series(date_trunc('month', NOW()) - (? - 1) * INTERVAL '1 month', "
                   + "date_trunc('month', NOW()), INTERVAL '1 month') AS m(mes) "
                   + "LEFT JOIN cliente c ON date_trunc('month', c.fecha_registro) = m.mes "
                   + "GROUP BY m.mes ORDER BY m.mes";
        List<ValorEtiqueta> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            ps.setInt(1, meses);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(new ValorEtiqueta(rs.getString(1), BigDecimal.valueOf(rs.getLong(2))));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar clientes nuevos", e);
        }
        return lista;
    }

    @Override
    public Optional<Cliente> buscarPorUsuario(int idUsuario) {
        return buscarUno(SELECT + "WHERE c.id_usuario = ?", ps -> ps.setInt(1, idUsuario));
    }

    @Override
    public Optional<Cliente> buscarPorId(int idCliente) {
        return buscarUno(SELECT + "WHERE c.id_cliente = ?", ps -> ps.setInt(1, idCliente));
    }

    @Override
    public Optional<Cliente> buscarPorDni(String dni) {
        return buscarUno(SELECT + "WHERE c.dni = ?", ps -> ps.setString(1, dni));
    }

    @Override
    public List<Cliente> buscar(Filtro filtro) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1 = 1 ");
        List<Object> parametros = new ArrayList<>();
        if (filtro.tieneTexto()) {
            sql.append("AND (LOWER(c.nombres || ' ' || c.apellidos) LIKE ? OR c.dni LIKE ?) ");
            parametros.add(filtro.getTextoLike());
            parametros.add(filtro.getTextoLike());
        }
        sql.append("ORDER BY c.id_cliente DESC LIMIT ? OFFSET ?");
        parametros.add(filtro.getTamano());
        parametros.add(filtro.getOffset());

        List<Cliente> lista = new ArrayList<>();
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql.toString())) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar clientes", e);
        }
        return lista;
    }

    @Override
    public int contar(Filtro filtro) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM cliente c WHERE 1 = 1 ");
        List<Object> parametros = new ArrayList<>();
        if (filtro.tieneTexto()) {
            sql.append("AND (LOWER(c.nombres || ' ' || c.apellidos) LIKE ? OR c.dni LIKE ?) ");
            parametros.add(filtro.getTextoLike());
            parametros.add(filtro.getTextoLike());
        }
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql.toString())) {
            aplicar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al contar clientes", e);
        }
    }

    @Override
    public int contarTodos() {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("SELECT COUNT(*) FROM cliente");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DAOException("Error al contar clientes", e);
        }
    }

    @FunctionalInterface
    private interface Parametros { void aplicar(PreparedStatement ps) throws SQLException; }

    private void aplicar(PreparedStatement ps, List<Object> parametros) throws SQLException {
        for (int i = 0; i < parametros.size(); i++) {
            ps.setObject(i + 1, parametros.get(i));
        }
    }

    private Optional<Cliente> buscarUno(String sql, Parametros parametros) {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            parametros.aplicar(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar cliente", e);
        }
    }

    private Cliente mapear(ResultSet rs) throws SQLException {
        Cliente c = new Cliente(rs.getInt("id_usuario"), rs.getString("dni"), rs.getString("nombres"),
                rs.getString("apellidos"), rs.getString("email"), rs.getString("telefono"));
        c.setIdCliente(rs.getInt("id_cliente"));
        c.setDireccion(rs.getString("direccion"));
        Timestamp registro = rs.getTimestamp("fecha_registro");
        c.setFechaRegistro(registro == null ? null : registro.toLocalDateTime());
        c.setUsername(rs.getString("username"));
        c.setTotalCuentas(rs.getInt("total_cuentas"));
        BigDecimal saldo = rs.getBigDecimal("saldo_total");
        c.setSaldoTotal(saldo == null ? BigDecimal.ZERO : saldo);
        return c;
    }
}
