package facilbank.model;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Reporte {
    private final String titulo;
    private final String subtitulo;
    private final List<String> encabezados;
    private final List<List<Object>> filas = new ArrayList<>();

    public Reporte(String titulo, String subtitulo, List<String> encabezados) {
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        this.encabezados = encabezados;
    }

    public Reporte agregar(Object... valores) {
        filas.add(Arrays.asList(valores));
        return this;
    }

    public String getTitulo() { return titulo; }
    public String getSubtitulo() { return subtitulo; }
    public List<String> getEncabezados() { return encabezados; }
    public List<List<Object>> getFilas() { return filas; }

    public String nombreArchivo(String extension) {
        String sinTildes = Normalizer.normalize(titulo.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        StringBuilder base = new StringBuilder();
        for (char c : sinTildes.toCharArray()) {
            boolean valido = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
            if (valido) {
                base.append(c);
            } else if (!base.isEmpty() && base.charAt(base.length() - 1) != '-') {
                base.append('-');
            }
        }
        while (!base.isEmpty() && base.charAt(base.length() - 1) == '-') {
            base.setLength(base.length() - 1);
        }
        return base + "." + extension;
    }
}
