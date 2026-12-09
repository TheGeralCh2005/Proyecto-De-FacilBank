package facilbank.model;

public class ModuloResumen {
    private final String nombre;
    private final int asignados;
    private final int total;

    public ModuloResumen(String nombre, int asignados, int total) {
        this.nombre = nombre;
        this.asignados = asignados;
        this.total = total;
    }

    public boolean isCompleto() { return asignados == total; }
    public String getNombre() { return nombre; }
    public int getAsignados() { return asignados; }
    public int getTotal() { return total; }
}
