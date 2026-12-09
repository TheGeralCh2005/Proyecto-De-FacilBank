package facilbank.patterns.strategy;

import facilbank.model.Alerta;
import facilbank.model.Movimiento;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReglaMontoElevado implements ReglaRiesgo {

    private final BigDecimal umbral;

    public ReglaMontoElevado(BigDecimal umbral) {
        this.umbral = umbral;
    }

    @Override
    public String nombre() {
        return "Monto elevado";
    }

    @Override
    public List<Alerta> evaluar(List<Movimiento> movimientos) {
        List<Alerta> alertas = new ArrayList<>();
        for (Movimiento m : movimientos) {
            if (m.getMonto().compareTo(umbral) >= 0) {
                alertas.add(new Alerta("ALERTA", "Operación de monto elevado",
                        m.getTipoLegible() + " de S/ " + String.format(Locale.US, "%,.2f", m.getMonto())
                                + " en la cuenta " + m.getNumeroCuenta() + " de " + m.getClienteNombre(),
                        "Movimiento " + m.getIdMovimiento()));
            }
        }
        return alertas;
    }
}
