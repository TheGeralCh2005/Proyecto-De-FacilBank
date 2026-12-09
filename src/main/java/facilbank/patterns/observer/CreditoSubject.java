package facilbank.patterns.observer;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import facilbank.model.Credito;
import java.util.ArrayList;
import java.util.List;

public class CreditoSubject {

    private static final Logger LOG = LoggerFactory.getLogger(CreditoSubject.class);
    private final List<CreditoObserver> observadores = new ArrayList<>();

    public void agregar(CreditoObserver observador) {
        observadores.add(observador);
    }

    public void quitar(CreditoObserver observador) {
        observadores.remove(observador);
    }

    public void notificar(Credito credito, String estadoAnterior) {
        for (CreditoObserver observador : observadores) {
            try {
                observador.actualizar(credito, estadoAnterior);
            } catch (RuntimeException e) {
                LOG.warn("Observador con error: {}", e.getMessage());
            }
        }
    }
}
