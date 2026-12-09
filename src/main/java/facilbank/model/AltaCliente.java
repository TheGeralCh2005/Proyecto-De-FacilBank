package facilbank.model;

import java.math.BigDecimal;

public class AltaCliente {
    private String dni;
    private String nombres;
    private String apellidos;
    private String email;
    private String telefono;
    private String direccion;
    private String tipoCuenta;
    private BigDecimal montoInicial;

    public String getDni() { return recortar(dni); }
    public void setDni(String dni) { this.dni = dni; }
    public String getNombres() { return recortar(nombres); }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return recortar(apellidos); }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getEmail() { return vacioANulo(email); }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return vacioANulo(telefono); }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return vacioANulo(direccion); }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String tipoCuenta) { this.tipoCuenta = tipoCuenta; }
    public BigDecimal getMontoInicial() { return montoInicial == null ? BigDecimal.ZERO : montoInicial; }
    public void setMontoInicial(BigDecimal montoInicial) { this.montoInicial = montoInicial; }

    private static String recortar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static String vacioANulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
