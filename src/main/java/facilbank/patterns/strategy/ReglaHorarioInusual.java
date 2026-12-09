package facilbank.patterns.strategy;

import facilbank.model.Alerta;
import facilbank.model.Movimiento;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReglaHorarioInusual implements ReglaRiesgo {

    private final int horaInicio;
    private final int horaFin;

    public ReglaHorarioInusual(int horaInicio, int horaFin) {
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    @Override
    public String nombre() {
        return "Horario inusual";
    }

    @Override
    public List<Alerta> evaluar(List<Movimiento> movimientos) {
        List<Alerta> alertas = new ArrayList<>();
        for (Movimiento m : movimientos) {
            int hora = m.getFecha().getHour();
            if (hora >= horaInicio || hora < horaFin) {
                alertas.add(new Alerta("AVISO", "Operación fuera de horario",
                        m.getTipoLegible() + " de S/ " + String.format(Locale.US, "%,.2f", m.getMonto())
                                + " a las " + String.format("%02d:%02d", hora, m.getFecha().getMinute())
                                + " en la cuenta " + m.getNumeroCuenta(),
                        "Movimiento " + m.getIdMovimiento()));
            }
        }
        return alertas;
    }
}
