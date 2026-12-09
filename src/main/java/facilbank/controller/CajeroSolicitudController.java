package facilbank.controller;

import facilbank.service.RegistroActividad;
import facilbank.service.SolicitudService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/cajero/solicitudes")
public class CajeroSolicitudController extends GestionSolicitudes {

    public CajeroSolicitudController(SolicitudService solicitudService, RegistroActividad registro) {
        super(solicitudService, registro, "/cajero/solicitudes");
    }
}
