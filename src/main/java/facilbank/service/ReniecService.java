package facilbank.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import facilbank.dao.ReniecDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.PersonaReniec;
import facilbank.util.Reloj;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ReniecService {

    private static final Logger LOG = LoggerFactory.getLogger(ReniecService.class);
    private static final Duration ESPERA = Duration.ofSeconds(10);

    private final ReniecDAO reniecDAO = DAOFactory.getReniecDAO();
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(ESPERA).build();
    private final String token;
    private final String url;

    public ReniecService(@Value("${decolecta.token:}") String token,
                         @Value("${decolecta.url:https://api.decolecta.com/v1/reniec/dni}") String url) {
        this.token = token == null ? "" : token.trim();
        this.url = url;
    }

    public boolean isConfigurado() {
        return !token.isEmpty();
    }

    public int consultasRealizadas() {
        return reniecDAO.totalConsultas();
    }

    public PersonaReniec consultar(String dni) {
        String documento = dni == null ? "" : dni.trim();
        if (!documento.matches("\\d{8}")) {
            throw new NegocioException("El DNI debe tener 8 dígitos.");
        }
        Optional<PersonaReniec> guardada = reniecDAO.buscar(documento);
        if (guardada.isPresent()) {
            return guardada.get();
        }
        if (!isConfigurado()) {
            throw new NegocioException("La consulta a RENIEC no está configurada. Agrega el token de Decolecta.");
        }
        PersonaReniec persona = llamarApi(documento);
        persona.setFechaConsulta(Reloj.ahora());
        reniecDAO.guardar(persona);
        return persona;
    }

    private PersonaReniec llamarApi(String dni) {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(url + "?numero=" + dni))
                .timeout(ESPERA)
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> respuesta;
        try {
            respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            LOG.warn("No se pudo conectar con el servicio RENIEC: {}", e.getMessage());
            throw new NegocioException("No se pudo conectar con RENIEC. Revisa tu conexión a internet e inténtalo de nuevo.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NegocioException("La consulta a RENIEC fue interrumpida.");
        }
        int estado = respuesta.statusCode();
        if (estado == 401 || estado == 403) {
            throw new NegocioException("Decolecta rechazó el token: revisa que sea correcto y que te queden consultas.");
        }
        if (estado == 429) {
            throw new NegocioException("Se alcanzó el límite de consultas de Decolecta. Inténtalo más tarde.");
        }
        if (estado == 400 || estado == 404 || estado == 422) {
            throw new NegocioException("RENIEC no tiene registrado el DNI " + dni + ".");
        }
        if (estado != 200) {
            LOG.warn("Respuesta inesperada del servicio RENIEC: HTTP {}", estado);
            throw new NegocioException("RENIEC no respondió correctamente (código " + estado + "). Inténtalo más tarde.");
        }
        return leer(dni, respuesta.body());
    }

    private PersonaReniec leer(String dni, String cuerpo) {
        try {
            JsonNode raiz = json.readTree(cuerpo);
            String nombres = texto(raiz, "first_name");
            String paterno = texto(raiz, "first_last_name");
            String materno = texto(raiz, "second_last_name");
            if (nombres.isEmpty() || paterno.isEmpty()) {
                throw new NegocioException("RENIEC no devolvió datos para el DNI " + dni + ".");
            }
            return new PersonaReniec(dni, nombres, paterno, materno.isEmpty() ? null : materno);
        } catch (IOException e) {
            throw new NegocioException("La respuesta de RENIEC no se pudo leer.");
        }
    }

    private static String texto(JsonNode raiz, String campo) {
        JsonNode nodo = raiz.get(campo);
        return nodo == null || nodo.isNull() ? "" : nodo.asText().trim();
    }

    public boolean coincide(String nombres, String apellidos, PersonaReniec persona) {
        List<String> nombresRegistrados = palabras(nombres);
        List<String> apellidosRegistrados = palabras(apellidos);
        List<String> nombresReniec = palabras(persona.getNombres());
        List<String> apellidosReniec = palabras(persona.getApellidos());
        if (nombresRegistrados.isEmpty() || apellidosRegistrados.isEmpty()) {
            return false;
        }
        boolean paternoIgual = apellidosRegistrados.get(0).equals(palabras(persona.getApellidoPaterno()).get(0));
        return paternoIgual && nombresReniec.containsAll(nombresRegistrados)
                && apellidosReniec.containsAll(apellidosRegistrados);
    }

    private static List<String> palabras(String texto) {
        if (texto == null) return List.of();
        String limpio = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z ]", " ")
                .trim();
        return limpio.isEmpty() ? List.of() : Arrays.asList(limpio.split("\\s+"));
    }
}
