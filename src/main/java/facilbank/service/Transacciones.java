package facilbank.service;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import facilbank.dao.DAOException;
import facilbank.util.ConexionBD;
import java.sql.Connection;
import java.sql.SQLException;

public final class Transacciones {

    private static final Logger LOG = LoggerFactory.getLogger(Transacciones.class);

    @FunctionalInterface
    public interface Operacion {
        void ejecutar(Connection conn) throws SQLException;
    }

    private Transacciones() { }

    public static void ejecutar(Operacion operacion) {
        Connection conn = null;
        try {
            conn = ConexionBD.getInstancia().nuevaConexion();
            conn.setAutoCommit(false);
            operacion.ejecutar(conn);
            conn.commit();
        } catch (NegocioException e) {
            revertir(conn);
            throw e;
        } catch (IllegalArgumentException | IllegalStateException e) {
            revertir(conn);
            throw new NegocioException(e.getMessage());
        } catch (SQLException | DAOException e) {
            revertir(conn);
            throw new NegocioException("No se pudo completar la operación. Intente nuevamente.", e);
        } finally {
            cerrar(conn);
        }
    }

    private static void revertir(Connection conn) {
        try {
            if (conn != null) conn.rollback();
        } catch (SQLException ignorada) {
            LOG.warn("No se pudo revertir la transacción");
        }
    }

    private static void cerrar(Connection conn) {
        try {
            if (conn != null) conn.close();
        } catch (SQLException ignorada) {
            LOG.warn("No se pudo cerrar la conexión de la transacción");
        }
    }
}
