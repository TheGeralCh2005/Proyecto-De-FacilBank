package facilbank.model;

import java.util.List;

public class Pagina<T> {
    private final List<T> contenido;
    private final int numero;
    private final int tamano;
    private final int total;

    public Pagina(List<T> contenido, int pagina, int tamano, int total) {
        this.contenido = contenido;
        this.numero = pagina;
        this.tamano = tamano;
        this.total = total;
    }

    public List<T> getContenido() { return contenido; }
    public int getPagina() { return numero; }
    public int getTamano() { return tamano; }
    public int getTotal() { return total; }

    public int getTotalPaginas() {
        return total == 0 ? 1 : (int) Math.ceil((double) total / tamano);
    }

    public boolean isHayAnterior() { return numero > 1; }
    public boolean isHaySiguiente() { return numero < getTotalPaginas(); }
    public int getDesde() { return total == 0 ? 0 : (numero - 1) * tamano + 1; }
    public int getHasta() { return Math.min(numero * tamano, total); }
    public boolean isVacia() { return contenido.isEmpty(); }
}
