package facilbank.dao;

import facilbank.model.Bitacora;
import facilbank.model.Filtro;
import facilbank.model.ValorEtiqueta;
import java.sql.Connection;
import java.util.List;

public interface BitacoraDAO {
    void insertar(Integer idUsuario, String accion, String detalle, String nivel, String ip);
    void insertar(Connection conn, Integer idUsuario, String accion, String detalle, String nivel, String ip);
    List<Bitacora> buscar(Filtro filtro);
    int contar(Filtro filtro);
    List<Bitacora> listarRecientes(int limite);
    List<ValorEtiqueta> conteoPorNivel(int dias);
    int contarDelDia();
}
