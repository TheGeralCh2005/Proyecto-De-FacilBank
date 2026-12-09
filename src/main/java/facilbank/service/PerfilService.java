package facilbank.service;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import facilbank.dao.ClienteDAO;
import facilbank.dao.UsuarioDAO;
import facilbank.dao.factory.DAOFactory;
import facilbank.model.Cliente;
import facilbank.model.Usuario;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PerfilService {

    private static final Logger LOG = LoggerFactory.getLogger(PerfilService.class);

    private static final List<String> EXTENSIONES = List.of("jpg", "jpeg", "png", "webp");
    private static final long TAMANO_MAXIMO = 2L * 1024 * 1024;

    private final UsuarioDAO usuarioDAO = DAOFactory.getUsuarioDAO();
    private final ClienteDAO clienteDAO = DAOFactory.getClienteDAO();
    private final AuthService authService;
    private final RegistroActividad registro;
    private final Path carpeta;

    public PerfilService(AuthService authService, RegistroActividad registro,
                         @Value("${facilbank.fotos.dir:fotos-perfil}") String directorio) {
        this.authService = authService;
        this.registro = registro;
        this.carpeta = Paths.get(directorio).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.carpeta);
        } catch (IOException e) {
            LOG.warn("No se pudo crear la carpeta de fotos: {}", this.carpeta);
        }
    }

    public Path getCarpeta() {
        return carpeta;
    }

    public Usuario obtener(int idUsuario) {
        return usuarioDAO.buscarPorId(idUsuario)
                .orElseThrow(() -> new NegocioException("El usuario no existe"));
    }

    public String guardarFoto(int idUsuario, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new NegocioException("Seleccione una imagen");
        }
        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new NegocioException("La imagen no debe superar los 2 MB");
        }
        String original = archivo.getOriginalFilename();
        String extension = extension(original);
        if (!EXTENSIONES.contains(extension)) {
            throw new NegocioException("Formato no permitido. Use JPG, PNG o WEBP.");
        }
        String tipo = archivo.getContentType();
        if (tipo == null || !tipo.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new NegocioException("El archivo no es una imagen válida");
        }
        String nombre = "usuario-" + idUsuario + "-" + System.currentTimeMillis() + "." + extension;
        try {
            Files.createDirectories(carpeta);
            Path destino = carpeta.resolve(nombre).normalize();
            if (!destino.startsWith(carpeta)) {
                throw new NegocioException("Nombre de archivo no permitido");
            }
            try (InputStream entrada = archivo.getInputStream()) {
                Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            borrarAnterior(idUsuario);
            usuarioDAO.actualizarFoto(idUsuario, nombre);
            registro.registrar(idUsuario, "FOTO_PERFIL", "Actualizó su foto de perfil");
            return nombre;
        } catch (IOException e) {
            throw new NegocioException("No se pudo guardar la imagen", e);
        }
    }

    public void quitarFoto(int idUsuario) {
        borrarAnterior(idUsuario);
        usuarioDAO.actualizarFoto(idUsuario, null);
        registro.registrar(idUsuario, "FOTO_PERFIL", "Quitó su foto de perfil");
    }

    public String actualizarNombre(int idUsuario, String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.trim().length() < 3) {
            throw new NegocioException("Escriba su nombre completo");
        }
        String limpio = nombreCompleto.trim().replaceAll("\\s+", " ");
        if (limpio.length() > 100) {
            throw new NegocioException("El nombre es demasiado largo");
        }
        usuarioDAO.actualizarDatos(idUsuario, limpio);
        registro.registrar(idUsuario, "PERFIL", "Actualizó sus datos de perfil");
        return limpio;
    }

    public void cambiarPassword(int idUsuario, String actual, String nueva, String confirmacion) {
        Usuario usuario = obtener(idUsuario);
        if (actual == null || !authService.coincide(actual, usuario.getPasswordHash())) {
            registro.registrar(idUsuario, "CAMBIO_CLAVE",
                    "Intento fallido de cambio de contraseña", RegistroActividad.AVISO, null);
            throw new NegocioException("La contraseña actual no es correcta");
        }
        if (nueva == null || nueva.length() < 8 || !nueva.matches(".*[A-Za-z].*") || !nueva.matches(".*\\d.*")) {
            throw new NegocioException("La nueva contraseña debe tener al menos 8 caracteres, con letras y números");
        }
        if (!nueva.equals(confirmacion)) {
            throw new NegocioException("La confirmación no coincide con la nueva contraseña");
        }
        if (nueva.equals(actual)) {
            throw new NegocioException("La nueva contraseña debe ser distinta de la actual");
        }
        usuarioDAO.actualizarPassword(idUsuario, authService.encriptar(nueva));
        registro.registrar(idUsuario, "CAMBIO_CLAVE", "Cambió su contraseña");
    }

    public Cliente cliente(int idCliente) {
        return clienteDAO.buscarPorId(idCliente).orElseThrow(() -> new NegocioException("El cliente no existe"));
    }

    public void actualizarContacto(int idUsuario, int idCliente, String email, String telefono, String direccion) {
        String correo = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        String celular = telefono == null ? "" : telefono.trim();
        String domicilio = direccion == null ? "" : direccion.trim();
        if (!correo.matches("[^@\\s]{1,64}@[^@\\s]+\\.[a-zA-Z]{2,}") || correo.length() > 100) {
            throw new NegocioException("El correo electrónico no es válido");
        }
        if (!celular.matches("\\d{6,15}")) {
            throw new NegocioException("El teléfono debe tener solo dígitos (6 a 15)");
        }
        if (domicilio.length() > 150) {
            throw new NegocioException("La dirección no puede superar los 150 caracteres");
        }
        if (clienteDAO.existeEmail(correo, idCliente)) {
            throw new NegocioException("Ese correo ya está registrado por otro cliente");
        }
        clienteDAO.actualizarContacto(idCliente, correo, celular, domicilio.isEmpty() ? null : domicilio);
        registro.registrar(idUsuario, "PERFIL", "Actualizó sus datos de contacto");
    }

    private void borrarAnterior(int idUsuario) {
        usuarioDAO.buscarPorId(idUsuario).ifPresent(u -> {
            if (u.getFotoPerfil() != null && !u.getFotoPerfil().isBlank()) {
                try {
                    Files.deleteIfExists(carpeta.resolve(u.getFotoPerfil()).normalize());
                } catch (IOException ignorada) {
                    LOG.warn("No se pudo borrar la foto anterior");
                }
            }
        });
    }

    private String extension(String nombre) {
        if (nombre == null || !nombre.contains(".")) return "";
        return nombre.substring(nombre.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
