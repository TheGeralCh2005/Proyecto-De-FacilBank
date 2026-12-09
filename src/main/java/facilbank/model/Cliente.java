package facilbank.model;

import java.time.LocalDateTime;

public class Cliente {
    private int idCliente;
    private int idUsuario;
    private String dni;
    private String nombres;
    private String apellidos;
    private String email;
    private String telefono;
    private String direccion;
    private LocalDateTime fechaRegistro;
    private String username;
    private int totalCuentas;
    private java.math.BigDecimal saldoTotal = java.math.BigDecimal.ZERO;

    public Cliente() { }

    public Cliente(int idUsuario, String dni, String nombres, String apellidos, String email, String telefono) {
        this.idUsuario = idUsuario;
        this.dni = dni;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.email = email;
        this.telefono = telefono;
    }

    public String getNombreCompleto() { return nombres + " " + apellidos; }

    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }
    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }
    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public int getTotalCuentas() { return totalCuentas; }
    public void setTotalCuentas(int totalCuentas) { this.totalCuentas = totalCuentas; }
    public java.math.BigDecimal getSaldoTotal() { return saldoTotal; }
    public void setSaldoTotal(java.math.BigDecimal saldoTotal) { this.saldoTotal = saldoTotal; }
}
