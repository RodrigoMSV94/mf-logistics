package com.mflogistica.web.controller;

import com.mflogistica.application.port.UserRepositoryPort;
import com.mflogistica.application.service.AuthService;
import com.mflogistica.infrastructure.config.SecurityConfig;
import com.mflogistica.infrastructure.persistence.entity.CargaDiariaAdminEntity;
import com.mflogistica.infrastructure.persistence.entity.EmpresaEntity;
import com.mflogistica.infrastructure.service.RepartoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = {RepartoAdminController.class, RepartoController.class, InicioController.class},
        properties = "app.security.crypto.aes-key=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
@Import(SecurityConfig.class)
class RepartoViewsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RepartoService repartoService;

    @MockBean
    private AuthService authService;

    @MockBean
    private UserRepositoryPort userRepositoryPort;

    @Test
    void shouldRenderAdminTemplateWithExistingBrandingAndModuleNavigation() throws Exception {
        when(repartoService.entregasDelDia(LocalDate.now())).thenReturn(List.of());
        when(repartoService.rentabilidad(LocalDate.now(), LocalDate.now())).thenReturn(List.of());
        when(repartoService.ranking(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth())).thenReturn(List.of());
        when(repartoService.rentabilidad(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
                .thenReturn(List.of());
        when(repartoService.solicitudesPendientesCount()).thenReturn(0L);

        mockMvc.perform(get("/admin").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("MF ADMIN · REPARTO")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("mf-logo-transparent.png")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Resumen operativo")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Cargas diarias")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Accesos rápidos")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Este mes")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/admin/rentabilidad?mes=" + YearMonth.now() + "\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ver análisis detallado del mes")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<details class=\"mt-8 rounded-2xl bg-white shadow-sm ring-1 ring-black/[.04]\">")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/dashboard/facturas\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Facturas emitidas")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Seguridad")));
    }

    @Test
    void shouldRenderDriverHomeWithMonthlyEarningsAndNavigation() throws Exception {
        when(repartoService.entregasEmpleado("driver", YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
                .thenReturn(List.of());
        mockMvc.perform(get("/reparto").with(user("driver").roles("CONDUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("MF REPARTO")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mis ganancias")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Acumulado de")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/reparto/reporte-diario\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Menú de reparto")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("name=\"foto\""))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Selecciona una opción para continuar."))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/css/responsive.css")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("sidebarToggle")));
    }

    @Test
    void shouldRenderMonthlyEarningsAtThePreviouslySharedReportUrl() throws Exception {
        when(repartoService.entregasEmpleado("driver", YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
                .thenReturn(List.of());

        mockMvc.perform(get("/reparto/reporte").with(user("driver").roles("CONDUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mis ganancias")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Reporte diario de entregas"))));
    }

    @Test
    void shouldShowTheRequestedMonthOnTheMonthlyEarningsHome() throws Exception {
        YearMonth requestedMonth = YearMonth.of(2026, 11);
        when(repartoService.entregasEmpleado("driver", requestedMonth.atDay(1), requestedMonth.atEndOfMonth()))
                .thenReturn(List.of());

        mockMvc.perform(get("/reparto").param("mes", requestedMonth.toString())
                        .with(user("driver").roles("ANDARIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("2026-11")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mis ganancias")));
    }

    @Test
    void shouldRenderOnlyTheSelectedDriverFeature() throws Exception {
        when(repartoService.empresas()).thenReturn(List.of());
        when(repartoService.entregasEmpleado("driver", YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
                .thenReturn(List.of());
        when(repartoService.solicitudesEmpleado("driver")).thenReturn(List.of());

        mockMvc.perform(get("/reparto/reporte-diario").with(user("driver").roles("CONDUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Reporte diario de entregas")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("name=\"foto\""))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("No hay reportes en este mes."))));

        mockMvc.perform(get("/reparto/solicitar-paquete").with(user("driver").roles("ANDARIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"foto\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Reporte diario de entregas"))));

        mockMvc.perform(get("/reparto/entregas").with(user("driver").roles("CONDUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mis entregas")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Sin solicitudes anteriores."))));

        mockMvc.perform(get("/reparto/solicitudes").with(user("driver").roles("CONDUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Historial de solicitudes")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("name=\"foto\""))));
    }

    @Test
    void shouldReturnToTheSelectedReportAfterSaving() throws Exception {
        mockMvc.perform(post("/reparto/entregas").with(user("driver").roles("CONDUCTOR")).with(csrf())
                        .param("fecha", "2026-12-03")
                        .param("empresaId", "7")
                        .param("cantidadAPuerta", "5")
                        .param("cantidadPudo", "2")
                        .param("cantidadDobleA", "1")
                        .param("cantidadIncidencias", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .redirectedUrl("/reparto/reporte-diario"));

        verify(repartoService).guardarEntrega(eq("driver"), any());
    }

    @Test
    void shouldReturnToPackageRequestPageAfterSubmittingEvidence() throws Exception {
        mockMvc.perform(multipart("/reparto/solicitudes-extra")
                        .file("foto", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff})
                        .with(user("driver").roles("CONDUCTOR"))
                        .with(csrf())
                        .param("fecha", "2026-12-03")
                        .param("empresaId", "7")
                        .param("tipoPaquete", "PUDO")
                        .param("observacion", "Sin escanear")
                        .contentType(org.springframework.http.MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .redirectedUrl("/reparto/solicitar-paquete"));

        verify(repartoService).solicitarExtra(eq("driver"), any(), any(), any(), any());
    }

    @Test
    void shouldSaveDailyLoadFromAdminUpdateForm() throws Exception {
        mockMvc.perform(post("/admin/cargas").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("fecha", "2026-12-03")
                        .param("empresaId", "7")
                        .param("cantidadAPuerta", "201")
                        .param("cantidadPudo", "21")
                        .param("cantidadDobleA", "14"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .redirectedUrl("/admin/cargas?fecha=2026-12-03"));

        verify(repartoService).guardarCarga(any());
    }

    @Test
    void shouldRenderEditableLoadsAsDirectFormsOnSmallScreens() throws Exception {
        LocalDate date = LocalDate.of(2026, 12, 3);
        EmpresaEntity company = new EmpresaEntity();
        company.setId(7L);
        company.setNombre("Empresa móvil");
        CargaDiariaAdminEntity load = new CargaDiariaAdminEntity();
        load.setId(42L);
        load.setFecha(date);
        load.setEmpresa(company);
        load.setCantidadAPuerta(200);
        load.setCantidadPudo(20);
        load.setCantidadDobleA(13);
        when(repartoService.cargasDe(date)).thenReturn(List.of(load));
        when(repartoService.empresas()).thenReturn(List.of(company));

        mockMvc.perform(get("/admin/cargas").param("fecha", date.toString())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("xl:hidden")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"empresaId\" value=\"7\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"cantidadAPuerta\" value=\"200\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"edit-load-42\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("form=\"edit-load-42\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Actualizar")));
    }

    @Test
    void shouldNotExposeAdminNavigationOnDriverSecurityPage() throws Exception {
        mockMvc.perform(get("/reparto/seguridad").with(user("driver").roles("CONDUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Cambiar contraseña")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("href=\"/admin/usuarios\""))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Facturas emitidas"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("id=\"dashboardSidebar\""))));
    }

    @Test
    void shouldRedirectAuthenticatedUsersToTheirRoleHome() throws Exception {
        mockMvc.perform(get("/inicio").with(user("admin").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .redirectedUrl("/admin"));
        mockMvc.perform(get("/inicio").with(user("driver").roles("ANDARIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .redirectedUrl("/reparto"));
    }

    @Test
    void shouldKeepAdminAndDriverRoutesSeparatedByRole() throws Exception {
        mockMvc.perform(get("/admin").with(user("driver").roles("CONDUCTOR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/reparto").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRenderEveryAdministrativeModule() throws Exception {
        when(repartoService.empleados()).thenReturn(List.of());
        when(repartoService.empresas()).thenReturn(List.of());
        when(repartoService.tarifasActuales()).thenReturn(List.of());
        when(repartoService.cargasDe(LocalDate.now())).thenReturn(List.of());
        when(repartoService.solicitudesPendientes()).thenReturn(List.of());
        when(repartoService.cuadre(LocalDate.now())).thenReturn(List.of());
        when(repartoService.rentabilidad(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
                .thenReturn(List.of());
        when(repartoService.ranking(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
                .thenReturn(List.of());

        for (String path : List.of("/admin/usuarios", "/admin/empresas", "/admin/tarifas",
                "/admin/cargas", "/admin/solicitudes", "/admin/cuadre",
                "/admin/rentabilidad", "/admin/ranking")) {
            mockMvc.perform(get(path).with(user("admin").roles("ADMIN")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("MF ADMIN · REPARTO")));
        }
    }
}
