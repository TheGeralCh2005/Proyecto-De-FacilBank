package facilbank.service;

public class UsuarioAutenticado {
    private final int idUsuario;
    private final String rol;
    private final String rolEtiqueta;
    private final String nombre;
    private final String iniciales;
    private final String foto;
    private final Integer idCliente;

    public UsuarioAutenticado(int idUsuario, String rol, String rolEtiqueta, String nombre, String iniciales,
                              String foto, Integer idCliente) {
        this.idUsuario = idUsuario;
        this.rol = rol;
        this.rolEtiqueta = rolEtiqueta;
        this.nombre = nombre;
        this.iniciales = iniciales;
        this.foto = foto;
        this.idCliente = idCliente;
    }

    public int getIdUsuario() { return idUsuario; }
    public String getRol() { return rol; }
    public String getRolEtiqueta() { return rolEtiqueta; }
    public String getNombre() { return nombre; }
    public String getIniciales() { return iniciales; }
    public String getFoto() { return foto; }
    public Integer getIdCliente() { return idCliente; }
}
