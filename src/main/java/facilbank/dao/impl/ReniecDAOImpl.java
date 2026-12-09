package facilbank.dao.impl;

import facilbank.dao.DAOException;
import facilbank.dao.ReniecDAO;
import facilbank.model.PersonaReniec;
import facilbank.util.ConexionBD;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

public class ReniecDAOImpl implements ReniecDAO {

    @Override
    public Optional<PersonaReniec> buscar(String dni) {
        String sql = "SELECT dni, nombres, apellido_paterno, apellido_materno, fecha_consulta "
                   + "FROM consulta_reniec WHERE dni = ?";
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                PersonaReniec p = new PersonaReniec(rs.getString("dni"), rs.getString("nombres"),
                        rs.getString("apellido_paterno"), rs.getString("apellido_materno"));
                Timestamp fecha = rs.getTimestamp("fecha_consulta");
                p.setFechaConsulta(fecha == null ? null : fecha.toLocalDateTime());
                return Optional.of(p);
            }
        } catch (SQLException e) {
            throw new DAOException("Error al leer la consulta RENIEC guardada", e);
        }
    }

    @Override
    public void guardar(PersonaReniec p) {
        String sql = "INSERT INTO consulta_reniec (dni, nombres, apellido_paterno, apellido_materno, fecha_consulta) "
                   + "VALUES (?,?,?,?,?) ON CONFLICT (dni) DO UPDATE SET nombres = EXCLUDED.nombres, "
                   + "apellido_paterno = EXCLUDED.apellido_paterno, apellido_materno = EXCLUDED.apellido_materno, "
                   + "fecha_consulta = EXCLUDED.fecha_consulta";
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion().prepareStatement(sql)) {
            ps.setString(1, p.getDni());
            ps.setString(2, p.getNombres());
            ps.setString(3, p.getApellidoPaterno());
            ps.setString(4, p.getApellidoMaterno());
            ps.setTimestamp(5, Timestamp.valueOf(p.getFechaConsulta()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al guardar la consulta RENIEC", e);
        }
    }

    @Override
    public int totalConsultas() {
        try (PreparedStatement ps = ConexionBD.getInstancia().getConexion()
                .prepareStatement("SELECT COUNT(*) FROM consulta_reniec");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DAOException("Error al contar consultas RENIEC", e);
        }
    }
}
