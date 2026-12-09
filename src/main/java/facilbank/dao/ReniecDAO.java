package facilbank.dao;

import facilbank.model.PersonaReniec;
import java.util.Optional;

public interface ReniecDAO {
    Optional<PersonaReniec> buscar(String dni);
    void guardar(PersonaReniec persona);
    int totalConsultas();
}
