package facilbank.model;

import java.time.LocalDateTime;

public class Usuario {
    private int idUsuario;
    private String username;
    private String passwordHash;
    private String nombreCompleto;
    private String fotoPerfil;
    private String rol;
    private int intentosFallidos;
    private boolean bloqueado;
    private boolean activo = true;
    private LocalDateTime ultimoAcceso;
    private String rolEtiqueta;
    private String estadoAcceso;

    public String getIniciales() {
        String base = (nombreCompleto == null || nombreCompleto.isBlank()) ? username : nombreCompleto;
        String[] partes = base.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, 1).toUpperCase();
        }
        return (partes[0].substring(0, 1) + partes[1].substring(0, 1)).toUpperCase();
    }

    public String getEstadoCuenta() {
        if (estadoAcceso != null) return estadoAcceso;
        if (!activo) return "INACTIVO";
        return bloqueado ? "BLOQUEADO" : "ACTIVO";
    }

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getFotoPerfil() { return fotoPerfil; }
    public void setFotoPerfil(String fotoPerfil) { this.fotoPerfil = fotoPerfil; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public int getIntentosFallidos() { return intentosFallidos; }
    public void setIntentosFallidos(int intentosFallidos) { this.intentosFallidos = intentosFallidos; }
    public boolean isBloqueado() { return bloqueado; }
    public void setBloqueado(boolean bloqueado) { this.bloqueado = bloqueado; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public LocalDateTime getUltimoAcceso() { return ultimoAcceso; }
    public void setUltimoAcceso(LocalDateTime ultimoAcceso) { this.ultimoAcceso = ultimoAcceso; }
    public String getRolEtiqueta() { return rolEtiqueta == null ? rol : rolEtiqueta; }
    public void setRolEtiqueta(String rolEtiqueta) { this.rolEtiqueta = rolEtiqueta; }
    public String getEstadoAcceso() { return estadoAcceso; }
    public void setEstadoAcceso(String estadoAcceso) { this.estadoAcceso = estadoAcceso; }
}
