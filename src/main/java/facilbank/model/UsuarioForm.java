package facilbank.model;

public class UsuarioForm {
    private String username;
    private String nombreCompleto;
    private String rol;
    private String password;
    private boolean activo = true;

    public String getUsername() { return username == null ? "" : username.trim().toLowerCase(); }
    public void setUsername(String username) { this.username = username; }
    public String getNombreCompleto() { return nombreCompleto == null ? "" : nombreCompleto.trim(); }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getPassword() { return password == null ? "" : password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
