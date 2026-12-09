package facilbank.model;

import java.util.Arrays;
import java.util.List;

public class Permiso {
    private int idPermiso;
    private String codigo;
    private String nombre;
    private String modulo;
    private String descripcion;
    private String rutas;
    private int orden;

    public List<String> getListaRutas() {
        return Arrays.stream(rutas.split(",")).map(String::trim).filter(r -> !r.isEmpty()).toList();
    }

    public String getRutaPrincipal() {
        return getListaRutas().get(0);
    }

    public boolean cubre(String ruta) {
        for (String prefijo : getListaRutas()) {
            if (ruta.equals(prefijo) || ruta.startsWith(prefijo + "/")) {
                return true;
            }
        }
        return false;
    }

    public int getIdPermiso() { return idPermiso; }
    public void setIdPermiso(int idPermiso) { this.idPermiso = idPermiso; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getModulo() { return modulo; }
    public void setModulo(String modulo) { this.modulo = modulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getRutas() { return rutas; }
    public void setRutas(String rutas) { this.rutas = rutas; }
    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }
}
