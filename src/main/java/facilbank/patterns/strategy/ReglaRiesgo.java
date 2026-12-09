package facilbank.patterns.strategy;

import facilbank.model.Alerta;
import facilbank.model.Movimiento;
import java.util.List;

public interface ReglaRiesgo {
    String nombre();
    List<Alerta> evaluar(List<Movimiento> movimientos);
}
