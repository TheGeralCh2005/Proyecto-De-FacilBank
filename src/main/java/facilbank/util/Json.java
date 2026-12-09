package facilbank.util;

import facilbank.model.SerieMensual;
import facilbank.model.ValorEtiqueta;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public final class Json {

    private Json() { }

    public static String serie(List<SerieMensual> datos) {
        StringBuilder json = new StringBuilder("{\"etiquetas\":[");
        for (int i = 0; i < datos.size(); i++) {
            if (i > 0) json.append(',');
            json.append('"').append(escapar(datos.get(i).getEtiqueta())).append('"');
        }
        json.append("],\"ingresos\":[");
        for (int i = 0; i < datos.size(); i++) {
            if (i > 0) json.append(',');
            json.append(numero(datos.get(i).getIngresos()));
        }
        json.append("],\"egresos\":[");
        for (int i = 0; i < datos.size(); i++) {
            if (i > 0) json.append(',');
            json.append(numero(datos.get(i).getEgresos()));
        }
        return json.append("]}").toString();
    }

    public static String valores(List<ValorEtiqueta> datos) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < datos.size(); i++) {
            if (i > 0) json.append(',');
            json.append("{\"etiqueta\":\"").append(escapar(datos.get(i).getEtiqueta()))
                .append("\",\"valor\":").append(numero(datos.get(i).getValor())).append('}');
        }
        return json.append(']').toString();
    }

    private static String numero(BigDecimal valor) {
        return valor == null ? "0" : String.format(Locale.US, "%.2f", valor);
    }

    private static String escapar(String texto) {
        if (texto == null) return "";
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
