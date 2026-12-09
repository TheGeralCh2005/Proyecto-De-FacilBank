package facilbank.patterns.strategy;

import facilbank.model.Alerta;
import facilbank.model.Movimiento;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReglaOperacionesFrecuentes implements ReglaRiesgo {

    private final int maximoPorDia;

    public ReglaOperacionesFrecuentes(int maximoPorDia) {
        this.maximoPorDia = maximoPorDia;
    }

    @Override
    public String nombre() {
        return "Operaciones frecuentes";
    }

    @Override
    public List<Alerta> evaluar(List<Movimiento> movimientos) {
        Map<String, Integer> conteo = new LinkedHashMap<>();
        Map<String, String> titulares = new LinkedHashMap<>();
        for (Movimiento m : movimientos) {
            String clave = m.getNumeroCuenta() + " | " + m.getFecha().toLocalDate();
            conteo.merge(clave, 1, Integer::sum);
            titulares.put(clave, m.getClienteNombre());
        }
        List<Alerta> alertas = new ArrayList<>();
        for (Map.Entry<String, Integer> entrada : conteo.entrySet()) {
            if (entrada.getValue() > maximoPorDia) {
                String[] partes = entrada.getKey().split(" \\| ");
                alertas.add(new Alerta("AVISO", "Alta frecuencia de operaciones",
                        entrada.getValue() + " operaciones el " + partes[1] + " en la cuenta "
                                + partes[0] + " de " + titulares.get(entrada.getKey()),
                        "Cuenta " + partes[0]));
            }
        }
        return alertas;
    }
}
