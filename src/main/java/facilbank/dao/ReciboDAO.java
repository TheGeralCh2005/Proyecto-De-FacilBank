package facilbank.dao;

import facilbank.model.Recibo;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

public interface ReciboDAO {
    List<Recibo> listar(String servicio, String codigo);
    boolean existe(String servicio, String codigo, String periodo);
    void insertar(Recibo recibo);
    List<Recibo> pendientesBloqueando(Connection conn, String servicio, String codigo);
    void marcarPagado(Connection conn, int idRecibo, int idMovimiento, LocalDateTime fecha);
    List<Recibo> frecuentes(int idCliente, int limite);
}
