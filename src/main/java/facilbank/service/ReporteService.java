package facilbank.service;

import facilbank.util.Reloj;

import facilbank.model.Alerta;
import facilbank.model.Bitacora;
import facilbank.model.Cliente;
import facilbank.model.Credito;
import facilbank.model.Cuenta;
import facilbank.model.Solicitud;
import facilbank.model.Usuario;
import facilbank.model.Cuota;
import facilbank.model.Movimiento;
import facilbank.model.Reporte;
import facilbank.patterns.strategy.ExportadorCsv;
import facilbank.patterns.strategy.ExportadorExcel;
import facilbank.patterns.strategy.ExportadorReporte;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ReporteService {

    private static final String FORMATO_EXCEL = "excel";
    private static final String COL_FECHA = "Fecha";
    private static final String COL_CLIENTE = "Cliente";
    private static final String COL_DETALLE = "Detalle";
    private static final String COL_MONTO = "Monto (S/)";
    private static final String COL_SALDO = "Saldo (S/)";

    private static final DateTimeFormatter MOMENTO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Map<String, ExportadorReporte> exportadores = Map.of(
            FORMATO_EXCEL, new ExportadorExcel(),
            "csv", new ExportadorCsv());

    public ExportadorReporte exportador(String formato) {
        ExportadorReporte elegido = exportadores.get(formato == null ? FORMATO_EXCEL : formato.toLowerCase());
        return elegido == null ? exportadores.get(FORMATO_EXCEL) : elegido;
    }

    public Reporte movimientos(String titulo, String subtitulo, List<Movimiento> movimientos) {
        Reporte reporte = new Reporte(titulo, encabezado(subtitulo),
                List.of(COL_FECHA, "Cuenta", "Operación", COL_DETALLE, "Comprobante", COL_MONTO, COL_SALDO));
        for (Movimiento m : movimientos) {
            reporte.agregar(m.getFecha(), m.getNumeroCuenta(), m.getTipoLegible(),
                    texto(m.getDescripcion()), texto(m.getNumeroComprobante()),
                    m.getMontoConSigno(), m.getSaldoPosterior());
        }
        return reporte;
    }

    public Reporte transacciones(String subtitulo, List<Movimiento> movimientos) {
        Reporte reporte = new Reporte("Reporte de transacciones", encabezado(subtitulo),
                List.of(COL_FECHA, COL_CLIENTE, "DNI", "Cuenta", "Operación", COL_DETALLE,
                        COL_MONTO, COL_SALDO, "Registrado por"));
        for (Movimiento m : movimientos) {
            reporte.agregar(m.getFecha(), texto(m.getClienteNombre()), texto(m.getClienteDni()),
                    m.getNumeroCuenta(), m.getTipoLegible(), texto(m.getDescripcion()),
                    m.getMonto(), m.getSaldoPosterior(), texto(m.getRegistradoPor()));
        }
        return reporte;
    }

    public Reporte clientes(String subtitulo, List<Cliente> clientes) {
        Reporte reporte = new Reporte("Reporte de clientes", encabezado(subtitulo),
                List.of("DNI", COL_CLIENTE, "Usuario", "Correo", "Teléfono", "Cuentas",
                        "Saldo total (S/)", "Registro"));
        for (Cliente c : clientes) {
            reporte.agregar(c.getDni(), c.getNombreCompleto(), texto(c.getUsername()), texto(c.getEmail()),
                    texto(c.getTelefono()), c.getTotalCuentas(), c.getSaldoTotal(), c.getFechaRegistro());
        }
        return reporte;
    }

    public Reporte bitacora(String subtitulo, List<Bitacora> registros) {
        Reporte reporte = new Reporte("Bitácora del sistema", encabezado(subtitulo),
                List.of(COL_FECHA, "Usuario", "Rol", "Acción", COL_DETALLE, "Nivel", "IP"));
        for (Bitacora b : registros) {
            reporte.agregar(b.getFecha(), texto(b.getUsuario()), texto(b.getRol()), b.getAccion(),
                    texto(b.getDetalle()), b.getNivel(), texto(b.getIp()));
        }
        return reporte;
    }

    public Reporte creditos(String subtitulo, List<Credito> creditos) {
        Reporte reporte = new Reporte("Reporte de créditos", encabezado(subtitulo),
                List.of("N.º", COL_CLIENTE, "DNI", COL_MONTO, "Plazo (meses)", "Tasa anual (%)",
                        "Cuota (S/)", "Estado", "Solicitud", "Resolución", "Asesor"));
        for (Credito c : creditos) {
            reporte.agregar(c.getIdCredito(), texto(c.getClienteNombre()), texto(c.getClienteDni()),
                    c.getMonto(), c.getPlazoMeses(), c.getTasaAnual(), c.cuotaMensual(),
                    c.getEstadoLegible(), c.getFechaSolicitud(), c.getFechaEvaluacion(), texto(c.getAsesor()));
        }
        return reporte;
    }

    public Reporte cronograma(Credito credito, List<Cuota> cuotas) {
        Reporte reporte = new Reporte("Cronograma de pagos del crédito " + credito.getIdCredito(),
                "Cliente: " + credito.getClienteNombre() + " · Generado el "
                        + Reloj.ahora().format(MOMENTO),
                List.of("Cuota", "Vencimiento", "Cuota (S/)", "Interés (S/)", "Capital (S/)", COL_SALDO));
        for (Cuota q : cuotas) {
            reporte.agregar(q.getNumero(), q.getVencimiento(), q.getCuota(), q.getInteres(),
                    q.getCapital(), q.getSaldo());
        }
        return reporte;
    }

    public Reporte alertas(String subtitulo, List<Alerta> alertas) {
        Reporte reporte = new Reporte("Reporte de riesgos", encabezado(subtitulo),
                List.of("Nivel", "Hallazgo", COL_DETALLE, "Referencia"));
        for (Alerta a : alertas) {
            reporte.agregar(a.getNivel(), a.getTitulo(), a.getDetalle(), a.getReferencia());
        }
        return reporte;
    }

    public Reporte usuarios(String subtitulo, List<Usuario> usuarios) {
        Reporte reporte = new Reporte("Reporte de usuarios", encabezado(subtitulo),
                List.of("Usuario", "Nombre", "Rol", "Estado", "Intentos fallidos", "Último acceso"));
        for (Usuario u : usuarios) {
            reporte.agregar(u.getUsername(), texto(u.getNombreCompleto()), u.getRolEtiqueta(), u.getEstadoCuenta(),
                    u.getIntentosFallidos(), u.getUltimoAcceso());
        }
        return reporte;
    }

    public Reporte cuentas(String subtitulo, List<Cuenta> cuentas) {
        Reporte reporte = new Reporte("Reporte de cuentas bancarias", encabezado(subtitulo),
                List.of("Número", COL_CLIENTE, "DNI", "Tipo", "Estado", COL_SALDO, "Apertura"));
        for (Cuenta c : cuentas) {
            reporte.agregar(c.getNumeroCuenta(), texto(c.getClienteNombre()), texto(c.getClienteDni()),
                    "AHORRO".equals(c.getTipo()) ? "Ahorro" : "Corriente", c.getEstado(), c.getSaldo(),
                    c.getFechaApertura());
        }
        return reporte;
    }

    public Reporte solicitudes(String subtitulo, List<Solicitud> solicitudes) {
        Reporte reporte = new Reporte("Reporte de solicitudes de apertura", encabezado(subtitulo),
                List.of("Código", COL_CLIENTE, "DNI", "Correo", "Cuenta solicitada", "Estado", "Motivo",
                        "Revisado por", "Cuenta asignada", "Solicitud", "Revisión", "Activación"));
        for (Solicitud s : solicitudes) {
            reporte.agregar(s.getCodigo(), s.getCliente().getNombreCompleto(), s.getCliente().getDni(),
                    texto(s.getCliente().getEmail()), s.getTipoCuentaLegible(), s.getEstado(), texto(s.getMotivo()),
                    texto(s.getRevisor()), texto(s.getNumeroCuenta()), s.getFechaSolicitud(), s.getFechaRevision(),
                    s.getFechaActivacion());
        }
        return reporte;
    }

    private String encabezado(String subtitulo) {
        String momento = "Generado el " + Reloj.ahora().format(MOMENTO);
        return (subtitulo == null || subtitulo.isBlank()) ? momento : subtitulo + " · " + momento;
    }

    private String texto(String valor) {
        return valor == null ? "" : valor;
    }
}
