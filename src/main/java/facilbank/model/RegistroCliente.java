package facilbank.model;

public class RegistroCliente {
    private String dni;
    private String nombres;
    private String apellidos;
    private String email;
    private String telefono;
    private String direccion;
    private String tipoCuenta;
    private String username;
    private String password;
    private String confirmacion;
    private boolean acepta;

    public String getDni() { return recortar(dni); }
    public void setDni(String dni) { this.dni = dni; }
    public String getNombres() { return recortar(nombres); }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return recortar(apellidos); }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getEmail() { return recortar(email).toLowerCase(); }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return recortar(telefono); }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return recortar(direccion); }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String tipoCuenta) { this.tipoCuenta = tipoCuenta; }
    public String getUsername() { return recortar(username).toLowerCase(); }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password == null ? "" : password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmacion() { return confirmacion == null ? "" : confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
    public boolean isAcepta() { return acepta; }
    public void setAcepta(boolean acepta) { this.acepta = acepta; }

    private static String recortar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
