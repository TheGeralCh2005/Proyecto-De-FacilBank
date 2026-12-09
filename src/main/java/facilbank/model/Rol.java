package facilbank.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Rol {
    private int idRol;
    private String nombre;
    private String etiqueta;
    private String descripcion;
    private boolean sistema;
    private boolean activo = true;
    private LocalDateTime fechaCreacion;
    private int totalUsuarios;
    private List<String> permisos = new ArrayList<>();
    private List<ModuloResumen> modulos = new ArrayList<>();

    public boolean isEsCliente() { return "CLIENTE".equals(nombre); }
    public boolean isEsAdmin() { return "ADMIN".equals(nombre); }
    public boolean isEliminable() { return !sistema && totalUsuarios == 0; }

    public int getIdRol() { return idRol; }
    public void setIdRol(int idRol) { this.idRol = idRol; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEtiqueta() { return etiqueta; }
    public void setEtiqueta(String etiqueta) { this.etiqueta = etiqueta; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public boolean isSistema() { return sistema; }
    public void setSistema(boolean sistema) { this.sistema = sistema; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public int getTotalUsuarios() { return totalUsuarios; }
    public void setTotalUsuarios(int totalUsuarios) { this.totalUsuarios = totalUsuarios; }
    public List<String> getPermisos() { return permisos; }
    public void setPermisos(List<String> permisos) { this.permisos = permisos; }
    public List<ModuloResumen> getModulos() { return modulos; }
    public void setModulos(List<ModuloResumen> modulos) { this.modulos = modulos; }
}
