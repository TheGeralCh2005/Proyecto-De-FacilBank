package facilbank.util;

import facilbank.service.NegocioException;
import jakarta.servlet.http.HttpSession;

public final class Sesion {
    public static final String USUARIO = "usuario";
    public static final String ID_USUARIO = "usuarioId";
    public static final String ROL = "rol";
    public static final String INICIALES = "iniciales";
    public static final String FOTO = "foto";
    public static final String ID_CLIENTE = "clienteId";
    public static final String ROL_ETIQUETA = "rolEtiqueta";
    public static final String INICIO = "inicio";
    public static final String SOLICITUD = "solicitudConsultada";
    public static final String CONSULTAS_FALLIDAS = "consultasFallidas";

    private Sesion() { }

    public static int idUsuario(HttpSession session) {
        Object valor = session.getAttribute(ID_USUARIO);
        if (valor == null) throw new NegocioException("La sesión expiró. Vuelva a ingresar.");
        return (Integer) valor;
    }

    public static int idCliente(HttpSession session) {
        Object valor = session.getAttribute(ID_CLIENTE);
        if (valor == null) throw new NegocioException("La sesión expiró. Vuelva a ingresar.");
        return (Integer) valor;
    }

    public static String rolActual(HttpSession session) {
        Object valor = session.getAttribute(ROL);
        return valor == null ? null : valor.toString();
    }
}
