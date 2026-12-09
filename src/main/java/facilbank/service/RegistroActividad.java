package facilbank.service;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import facilbank.dao.BitacoraDAO;
import facilbank.dao.factory.DAOFactory;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.Connection;
import org.springframework.stereotype.Service;

@Service
public class RegistroActividad {

    private static final Logger LOG = LoggerFactory.getLogger(RegistroActividad.class);

    public static final String INFO = "INFO";
    public static final String AVISO = "AVISO";
    public static final String ALERTA = "ALERTA";

    private final BitacoraDAO bitacoraDAO = DAOFactory.getBitacoraDAO();

    public void registrar(Integer idUsuario, String accion, String detalle) {
        registrar(idUsuario, accion, detalle, INFO, null);
    }

    public void registrar(Integer idUsuario, String accion, String detalle, String nivel, String ip) {
        try {
            bitacoraDAO.insertar(idUsuario, accion, detalle, nivel, ip);
        } catch (RuntimeException e) {
            LOG.warn("No se pudo escribir en la bitácora: {}", e.getMessage());
        }
    }

    public void registrar(Connection conn, Integer idUsuario, String accion, String detalle, String nivel) {
        bitacoraDAO.insertar(conn, idUsuario, accion, detalle, nivel, null);
    }

    public String ip(HttpServletRequest request) {
        if (request == null) return null;
        String reenviada = request.getHeader("X-Forwarded-For");
        if (reenviada != null && !reenviada.isBlank()) {
            return reenviada.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
