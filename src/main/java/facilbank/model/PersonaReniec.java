package facilbank.model;

import java.time.LocalDateTime;

public class PersonaReniec {
    private final String dni;
    private final String nombres;
    private final String apellidoPaterno;
    private final String apellidoMaterno;
    private LocalDateTime fechaConsulta;

    public PersonaReniec(String dni, String nombres, String apellidoPaterno, String apellidoMaterno) {
        this.dni = dni;
        this.nombres = nombres;
        this.apellidoPaterno = apellidoPaterno;
        this.apellidoMaterno = apellidoMaterno;
    }

    public String getApellidos() {
        return apellidoMaterno == null || apellidoMaterno.isBlank()
                ? apellidoPaterno : apellidoPaterno + " " + apellidoMaterno;
    }

    public String getNombreCompleto() {
        return nombres + " " + getApellidos();
    }

    public String getDni() { return dni; }
    public String getNombres() { return nombres; }
    public String getApellidoPaterno() { return apellidoPaterno; }
    public String getApellidoMaterno() { return apellidoMaterno; }
    public LocalDateTime getFechaConsulta() { return fechaConsulta; }
    public void setFechaConsulta(LocalDateTime fechaConsulta) { this.fechaConsulta = fechaConsulta; }
}
