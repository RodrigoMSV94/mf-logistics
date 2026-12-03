package com.mflogistica.web.controller;

import com.mflogistica.application.dto.EntregaDiariaForm;
import com.mflogistica.application.dto.SolicitudExtraForm;
import com.mflogistica.application.service.AuthService;
import com.mflogistica.domain.model.TipoPaquete;
import com.mflogistica.infrastructure.persistence.entity.EmpresaEntity;
import com.mflogistica.infrastructure.service.RepartoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Controller
@RequestMapping("/reparto")
public class RepartoController {

    private final RepartoService reparto;
    private final AuthService authService;

    public RepartoController(RepartoService reparto, AuthService authService) {
        this.reparto = reparto;
        this.authService = authService;
    }

    @GetMapping
    public String portal(@RequestParam(required = false) YearMonth mes,
                         Authentication authentication, Model model) {
        model.addAttribute("view", "inicio");
        return resumenMensual(mes, authentication, model);
    }

    @GetMapping("/reporte")
    public String reporteMensual(@RequestParam(required = false) YearMonth mes,
                                 Authentication authentication, Model model) {
        model.addAttribute("view", "inicio");
        return resumenMensual(mes, authentication, model);
    }

    private String resumenMensual(YearMonth mes, Authentication authentication, Model model) {
        YearMonth month = mes == null ? YearMonth.now() : mes;
        cargarAcumuladoMensual(authentication, model, month);
        return "reparto";
    }

    @GetMapping("/reporte-diario")
    public String reporteDiario(Authentication authentication, Model model) {
        model.addAttribute("view", "reporte");
        model.addAttribute("currentUsername", authentication.getName());
        model.addAttribute("empresas", empresasActivas());
        model.addAttribute("entregaForm", new EntregaDiariaForm(LocalDate.now(), null, 0, 0, 0, 0));
        return "reparto";
    }

    @GetMapping("/solicitar-paquete")
    public String formularioSolicitud(Authentication authentication, Model model) {
        model.addAttribute("view", "solicitar");
        model.addAttribute("currentUsername", authentication.getName());
        model.addAttribute("empresas", empresasActivas());
        model.addAttribute("tipoPaquetes", TipoPaquete.values());
        model.addAttribute("solicitudForm", new SolicitudExtraForm(LocalDate.now(), null, null, ""));
        return "reparto";
    }

    @GetMapping("/entregas")
    public String entregas(@RequestParam(required = false) YearMonth mes,
                           Authentication authentication, Model model) {
        YearMonth month = mes == null ? YearMonth.now() : mes;
        model.addAttribute("view", "entregas");
        cargarAcumuladoMensual(authentication, model, month);
        return "reparto";
    }

    private void cargarAcumuladoMensual(Authentication authentication, Model model, YearMonth month) {
        var deliveries = reparto.entregasEmpleado(authentication.getName(), month.atDay(1), month.atEndOfMonth());
        var total = deliveries.stream().map(row ->
                row.getTarifasPagoAplicadas().getAPuerta().multiply(java.math.BigDecimal.valueOf(row.getCantidadAPuerta()))
                        .add(row.getTarifasPagoAplicadas().getPudo().multiply(java.math.BigDecimal.valueOf(row.getCantidadPudo())))
                        .add(row.getTarifasPagoAplicadas().getDobleA().multiply(java.math.BigDecimal.valueOf(row.getCantidadDobleA()))))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        model.addAttribute("mes", month);
        model.addAttribute("currentUsername", authentication.getName());
        model.addAttribute("entregas", deliveries);
        model.addAttribute("acumulado", total);
    }

    @GetMapping("/solicitudes")
    public String solicitudes(Authentication authentication, Model model) {
        model.addAttribute("view", "solicitudes");
        model.addAttribute("currentUsername", authentication.getName());
        model.addAttribute("solicitudes", reparto.solicitudesEmpleado(authentication.getName()));
        return "reparto";
    }

    private List<EmpresaEntity> empresasActivas() {
        return reparto.empresas().stream().filter(company -> company.isActiva()).toList();
    }

    @PostMapping("/entregas")
    public String guardarEntrega(@Valid @ModelAttribute("entregaForm") EntregaDiariaForm form,
                                 BindingResult result, Authentication authentication,
                                 RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", "Comprueba la fecha, empresa y cantidades no negativas.");
        } else {
            try {
                reparto.guardarEntrega(authentication.getName(), form);
                redirect.addFlashAttribute("success", "Reporte diario guardado. Se conservaron las tarifas congeladas.");
            } catch (RuntimeException exception) {
                redirect.addFlashAttribute("error", "No se pudo guardar el reporte: " + exception.getMessage());
            }
        }
        return "redirect:/reparto/reporte-diario";
    }

    @PostMapping(value = "/solicitudes-extra", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String solicitarExtra(@Valid @ModelAttribute("solicitudForm") SolicitudExtraForm form,
                                 BindingResult result,
                                 @RequestParam("foto") MultipartFile photo,
                                 Authentication authentication, RedirectAttributes redirect) {
        if (result.hasErrors() || photo == null || photo.isEmpty()) {
            redirect.addFlashAttribute("error", "Indica fecha, empresa, tipo y adjunta obligatoriamente una foto.");
            return "redirect:/reparto/solicitar-paquete";
        }
        try {
            reparto.solicitarExtra(authentication.getName(), form, photo.getBytes(),
                    photo.getContentType(), photo.getOriginalFilename());
            redirect.addFlashAttribute("success",
                    "Solicitud enviada con fotografía. El esperado aumentó; lo entregado no cambia y se registra al final del día.");
        } catch (java.io.IOException exception) {
            redirect.addFlashAttribute("error", "No se pudo leer la foto adjunta. Vuelve a seleccionarla.");
        } catch (IllegalArgumentException | IllegalStateException | java.util.NoSuchElementException exception) {
            redirect.addFlashAttribute("error", "No se pudo enviar la solicitud: " + exception.getMessage());
        }
        return "redirect:/reparto/solicitar-paquete";
    }

    @GetMapping("/seguridad")
    public String seguridad(Model model) {
        model.addAttribute("securityAction", "/reparto/seguridad");
        return "security-settings";
    }

    @PostMapping("/seguridad")
    public String cambiarClave(@RequestParam String currentPassword, @RequestParam String newPassword,
                               @RequestParam String confirmPassword, Authentication authentication,
                               HttpServletRequest request, Model model) {
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("securityAction", "/reparto/seguridad");
            model.addAttribute("error", "La nueva contraseña y su confirmación no coinciden.");
            return "security-settings";
        }
        if (!authService.changePassword(authentication.getName(), currentPassword, newPassword)) {
            model.addAttribute("securityAction", "/reparto/seguridad");
            model.addAttribute("error", "No se pudo cambiar la contraseña. Verifica la clave actual y el mínimo de 16 caracteres.");
            return "security-settings";
        }
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return "redirect:/login?passwordChanged";
    }
}
