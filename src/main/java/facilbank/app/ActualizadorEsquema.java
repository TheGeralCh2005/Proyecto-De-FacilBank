package facilbank.app;

import facilbank.dao.DAOException;
import facilbank.util.ConexionBD;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class ActualizadorEsquema implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(ActualizadorEsquema.class);
    private static final String SCRIPT = "/db/actualizacion.sql";

    @Override
    public void run(String... args) {
        String contenido = leerScript();
        int ejecutadas = 0;
        try (Connection conn = ConexionBD.getInstancia().nuevaConexion();
             Statement st = conn.createStatement()) {
            for (String sentencia : contenido.split(";\\s*(\\r?\\n|$)")) {
                String limpia = sentencia.trim();
                if (!limpia.isEmpty()) {
                    st.execute(limpia);
                    ejecutadas++;
                }
            }
        } catch (SQLException e) {
            throw new DAOException("No se pudo actualizar la estructura de la base de datos", e);
        }
        LOG.info(">>> Base de datos verificada ({} sentencias de actualización)", ejecutadas);
    }

    private String leerScript() {
        try (InputStream in = ActualizadorEsquema.class.getResourceAsStream(SCRIPT)) {
            if (in == null) {
                throw new IllegalStateException("No se encontró " + SCRIPT);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + SCRIPT, e);
        }
    }
}
