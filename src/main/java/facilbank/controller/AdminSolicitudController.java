package facilbank.controller;

import facilbank.service.RegistroActividad;
import facilbank.service.SolicitudService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/solicitudes")
public class AdminSolicitudController extends GestionSolicitudes {

    public AdminSolicitudController(SolicitudService solicitudService, RegistroActividad registro) {
        super(solicitudService, registro, "/admin/solicitudes");
    }
}
