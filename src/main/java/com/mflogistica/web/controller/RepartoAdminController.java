package com.mflogistica.web.controller;

import com.mflogistica.application.dto.CargaDiariaForm;
import com.mflogistica.application.dto.EmpleadoForm;
import com.mflogistica.application.dto.EmpresaForm;
import com.mflogistica.application.dto.TarifaEmpresaForm;
import com.mflogistica.domain.model.TipoDocumento;
import com.mflogistica.domain.model.RolUsuario;
import com.mflogistica.infrastructure.persistence.entity.TarifaEmpresaEntity;
import com.mflogistica.infrastructure.service.RepartoService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class RepartoAdminController {

    private static final Logger logger = LoggerFactory.getLogger(RepartoAdminController.class);
    private final RepartoService reparto;

    public RepartoAdminController(RepartoService reparto) {
        this.reparto = reparto;
    }

    @GetMapping
    public String dashboard(Authentication authentication, Model model) {
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        var dayDeliveries = reparto.entregasDelDia(today);
        var dayCompanies = reparto.rentabilidad(today, today);
        var monthRanking = reparto.ranking(month.atDay(1), month.atEndOfMonth());
        var monthCompanies = reparto.rentabilidad(month.atDay(1), month.atEndOfMonth());
        model.addAttribute("view", "dashboard");
        model.addAttribute("currentUsername", authentication.getName());
        model.addAttribute("today", today);
        model.addAttribute("currentMonth", month);
        model.addAttribute("dayPackages", dayDeliveries.stream()
                .mapToInt(row -> row.getCantidadAPuerta() + row.getCantidadPudo() + row.getCantidadDobleA()).sum());
        model.addAttribute("dayIncome", dayCompanies.stream().map(row -> row.ingresos())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("dayCost", dayCompanies.stream().map(row -> row.costes())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("dayMargin", dayCompanies.stream().map(row -> row.margen())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("monthPackages", monthRanking.stream()
                .mapToInt(row -> row.cantidadAPuerta() + row.cantidadPudo() + row.cantidadDobleA()).sum());
        model.addAttribute("monthIncome", monthCompanies.stream().map(row -> row.ingresos())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("monthCost", monthCompanies.stream().map(row -> row.costes())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("monthMargin", monthCompanies.stream().map(row -> row.margen())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("pendingCount", reparto.solicitudesPendientesCount());
        model.addAttribute("ranking", monthRanking);
        model.addAttribute("companies", monthCompanies);
        return "admin-panel";
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("view", "usuarios");
        model.addAttribute("empleados", reparto.empleados());
        model.addAttribute("empleadoForm", new EmpleadoForm("", "", null, "", null));
        model.addAttribute("roles", RolUsuario.values());
        model.addAttribute("documentTypes", TipoDocumento.values());
        return "admin-panel";
    }

    @PostMapping("/usuarios")
    public String crearUsuario(@Valid @ModelAttribute("empleadoForm") EmpleadoForm form,
                               BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("view", "usuarios");
            model.addAttribute("empleados", reparto.empleados());
            model.addAttribute("roles", RolUsuario.values());
            model.addAttribute("documentTypes", TipoDocumento.values());
            return "admin-panel";
        }
        try {
            String username = reparto.crearEmpleado(form);
            redirect.addFlashAttribute("success", "Usuario creado. Usuario y clave inicial: " + username);
            return "redirect:/admin/usuarios";
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/admin/usuarios";
        }
    }

    @PostMapping("/usuarios/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes redirect) {
        reparto.cambiarEstadoEmpleado(id);
        redirect.addFlashAttribute("success", "Estado del usuario actualizado.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/resetear-clave")
    public String resetearClave(@PathVariable Long id, RedirectAttributes redirect) {
        reparto.resetearClaveEmpleado(id);
        redirect.addFlashAttribute("success", "La clave se restableció al nombre de usuario.");
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/usuarios/{id}/clave")
    public ResponseEntity<String> verClave(@PathVariable Long id) {
        try {
            return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN)
                    .header(org.springframework.http.HttpHeaders.CACHE_CONTROL, "no-store")
                    .header("X-Content-Type-Options", "nosniff")
                    .body(reparto.verClaveEmpleado(id));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT)
                    .contentType(MediaType.TEXT_PLAIN)
                    .header(org.springframework.http.HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(exception.getMessage());
        }
    }

    @GetMapping("/empresas")
    public String empresas(Model model) {
        model.addAttribute("view", "empresas");
        model.addAttribute("empresas", reparto.empresas());
        model.addAttribute("empresaForm", new EmpresaForm(null, "", true));
        return "admin-panel";
    }

    @PostMapping("/empresas")
    public String guardarEmpresa(@Valid @ModelAttribute("empresaForm") EmpresaForm form,
                                 BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("view", "empresas");
            model.addAttribute("empresas", reparto.empresas());
            return "admin-panel";
        }
        try {
            reparto.guardarEmpresa(form);
            redirect.addFlashAttribute("success", "Empresa guardada correctamente.");
        } catch (RuntimeException exception) {
            redirect.addFlashAttribute("error", "No se pudo guardar la empresa. Comprueba que el nombre no esté duplicado.");
        }
        return "redirect:/admin/empresas";
    }

    @GetMapping("/tarifas")
    public String tarifas(@RequestParam(required = false) Long empresaId, Model model) {
        var companies = reparto.empresas();
        Map<Long, TarifaEmpresaEntity> rates = reparto.tarifasActuales().stream()
                .collect(Collectors.toMap(row -> row.getEmpresa().getId(), Function.identity()));
        model.addAttribute("view", "tarifas");
        model.addAttribute("empresas", companies);
        model.addAttribute("tarifas", rates);
        if (empresaId != null && rates.containsKey(empresaId)) {
            var rate = rates.get(empresaId);
            model.addAttribute("tarifaForm", new TarifaEmpresaForm(empresaId,
                    rate.getTarifasIngreso().getAPuerta(), rate.getTarifasIngreso().getPudo(),
                    rate.getTarifasIngreso().getDobleA(), rate.getTarifasPagoConductor().getAPuerta(),
                    rate.getTarifasPagoConductor().getPudo(), rate.getTarifasPagoConductor().getDobleA(),
                    rate.getTarifasPagoAndarin().getAPuerta(), rate.getTarifasPagoAndarin().getPudo(),
                    rate.getTarifasPagoAndarin().getDobleA()));
        } else {
            model.addAttribute("tarifaForm", new TarifaEmpresaForm(empresaId, null, null, null,
                    null, null, null, null, null, null));
        }
        return "admin-panel";
    }

    @PostMapping("/tarifas")
    public String guardarTarifas(@Valid @ModelAttribute("tarifaForm") TarifaEmpresaForm form,
                                 BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", "Completa todas las tarifas con valores iguales o superiores a 0,00 €.");
            return "redirect:/admin/tarifas?empresaId=" + form.empresaId();
        }
        reparto.guardarTarifas(form);
        redirect.addFlashAttribute("success", "Tarifas actualizadas. Los registros históricos no cambian.");
        return "redirect:/admin/tarifas?empresaId=" + form.empresaId();
    }

    @GetMapping("/cargas")
    public String cargas(@RequestParam(required = false) LocalDate fecha, Model model) {
        LocalDate day = fecha == null ? LocalDate.now() : fecha;
        model.addAttribute("view", "cargas");
        model.addAttribute("fecha", day);
        model.addAttribute("cargas", reparto.cargasDe(day));
        model.addAttribute("empresas", reparto.empresas().stream().filter(company -> company.isActiva()).toList());
        model.addAttribute("cargaForm", new CargaDiariaForm(day, null, 0, 0, 0));
        return "admin-panel";
    }

    @PostMapping("/cargas")
    public String guardarCarga(@Valid @ModelAttribute("cargaForm") CargaDiariaForm form,
                               BindingResult result, Authentication authentication, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            logger.warn("Carga diaria rechazada por datos inválidos: usuario={}, fecha={}, empresaId={}",
                    authentication.getName(), form.fecha(), form.empresaId());
            redirect.addFlashAttribute("error", "Revisa la fecha, empresa y cantidades no negativas.");
        } else {
            try {
                reparto.guardarCarga(form);
                logger.info("Carga diaria guardada: usuario={}, fecha={}, empresaId={}, aPuerta={}, pudo={}, dobleA={}",
                        authentication.getName(), form.fecha(), form.empresaId(), form.cantidadAPuerta(),
                        form.cantidadPudo(), form.cantidadDobleA());
                redirect.addFlashAttribute("success", "Parte de salida guardado. Las tarifas congeladas de este día se conservan.");
            } catch (RuntimeException exception) {
                logger.error("No se pudo guardar la carga diaria: usuario={}, fecha={}, empresaId={}",
                        authentication.getName(), form.fecha(), form.empresaId(), exception);
                redirect.addFlashAttribute("error", "No se pudo guardar la carga: " + exception.getMessage());
            }
        }
        return "redirect:/admin/cargas?fecha=" + form.fecha();
    }

    @GetMapping("/solicitudes")
    public String solicitudes(Model model) {
        model.addAttribute("view", "solicitudes");
        model.addAttribute("solicitudes", reparto.solicitudesPendientes());
        return "admin-panel";
    }

    @PostMapping("/solicitudes/{id}")
    public String resolverSolicitud(@PathVariable Long id, @RequestParam boolean aprobar,
                                    Authentication authentication, RedirectAttributes redirect) {
        try {
            reparto.resolverSolicitud(id, authentication.getName(), aprobar);
            redirect.addFlashAttribute("success", aprobar
                    ? "Solicitud aprobada. El esperado ya se actualizó al enviarse; el repartidor registra lo entregado al final del día."
                    : "Solicitud rechazada. El paquete se retiró del esperado.");
        } catch (RuntimeException exception) {
            redirect.addFlashAttribute("error", "No se pudo resolver la solicitud: " + exception.getMessage());
        }
        return "redirect:/admin/solicitudes";
    }

    @GetMapping("/cuadre")
    public String cuadre(@RequestParam(required = false) LocalDate fecha, Model model) {
        LocalDate day = fecha == null ? LocalDate.now() : fecha;
        model.addAttribute("view", "cuadre");
        model.addAttribute("fecha", day);
        model.addAttribute("cuadre", reparto.cuadre(day));
        return "admin-panel";
    }

    @GetMapping("/rentabilidad")
    public String rentabilidad(@RequestParam(required = false) YearMonth mes, Model model) {
        YearMonth month = mes == null ? YearMonth.now() : mes;
        model.addAttribute("view", "rentabilidad");
        model.addAttribute("mes", month);
        model.addAttribute("rentabilidad", reparto.rentabilidad(month.atDay(1), month.atEndOfMonth()));
        return "admin-panel";
    }

    @GetMapping("/ranking")
    public String ranking(@RequestParam(required = false) YearMonth mes, Model model) {
        YearMonth month = mes == null ? YearMonth.now() : mes;
        model.addAttribute("view", "ranking");
        model.addAttribute("mes", month);
        model.addAttribute("ranking", reparto.ranking(month.atDay(1), month.atEndOfMonth()));
        return "admin-panel";
    }

    @GetMapping("/empleados/{id}")
    public String perfilEmpleado(@PathVariable Long id, @RequestParam(required = false) YearMonth mes, Model model) {
        YearMonth month = mes == null ? YearMonth.now() : mes;
        var employee = reparto.empleado(id);
        var entries = reparto.entregasEmpleado(employee.username(), month.atDay(1), month.atEndOfMonth());
        model.addAttribute("view", "perfil");
        model.addAttribute("empleado", employee);
        model.addAttribute("mes", month);
        model.addAttribute("entregas", entries);
        model.addAttribute("historialMensual", reparto.historialEmpleado(id, month));
        model.addAttribute("acumulado", entries.stream().map(row ->
                row.getTarifasPagoAplicadas().getAPuerta().multiply(java.math.BigDecimal.valueOf(row.getCantidadAPuerta()))
                        .add(row.getTarifasPagoAplicadas().getPudo().multiply(java.math.BigDecimal.valueOf(row.getCantidadPudo())))
                        .add(row.getTarifasPagoAplicadas().getDobleA().multiply(java.math.BigDecimal.valueOf(row.getCantidadDobleA()))))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        return "admin-panel";
    }
}
