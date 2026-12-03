package com.mflogistica.infrastructure.service;

import com.mflogistica.application.dto.EmpleadoForm;
import com.mflogistica.application.dto.EntregaDiariaForm;
import com.mflogistica.application.dto.SolicitudExtraForm;
import com.mflogistica.domain.model.TipoDocumento;
import com.mflogistica.domain.model.RolUsuario;
import com.mflogistica.domain.model.EstadoUsuario;
import com.mflogistica.domain.model.EstadoSolicitudPaquete;
import com.mflogistica.domain.model.TipoPaquete;
import com.mflogistica.infrastructure.persistence.entity.EmpresaEntity;
import com.mflogistica.infrastructure.persistence.entity.CargaDiariaAdminEntity;
import com.mflogistica.infrastructure.persistence.entity.RegistroEntregaDiariaEntity;
import com.mflogistica.infrastructure.persistence.entity.SolicitudPaqueteExtraEntity;
import com.mflogistica.infrastructure.persistence.entity.TarifaEmpresaEntity;
import com.mflogistica.infrastructure.persistence.entity.TarifasIngresoEmbeddable;
import com.mflogistica.infrastructure.persistence.entity.TarifasPagoEmbeddable;
import com.mflogistica.infrastructure.persistence.entity.UserEntity;
import com.mflogistica.infrastructure.persistence.mapper.UserMapper;
import com.mflogistica.infrastructure.persistence.repository.SpringDataCargaDiariaRepository;
import com.mflogistica.infrastructure.persistence.repository.SpringDataEmpresaRepository;
import com.mflogistica.infrastructure.persistence.repository.SpringDataRegistroEntregaRepository;
import com.mflogistica.infrastructure.persistence.repository.SpringDataSolicitudPaqueteExtraRepository;
import com.mflogistica.infrastructure.persistence.repository.SpringDataTarifaEmpresaRepository;
import com.mflogistica.infrastructure.persistence.repository.SpringDataUserRepository;
import com.mflogistica.infrastructure.security.AesGcmPasswordEncoder;
import com.mflogistica.infrastructure.security.CryptoService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RepartoServiceTest {

    private static final String KEY = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private final SpringDataUserRepository users = mock(SpringDataUserRepository.class);
    private final SpringDataEmpresaRepository companies = mock(SpringDataEmpresaRepository.class);
    private final SpringDataTarifaEmpresaRepository rates = mock(SpringDataTarifaEmpresaRepository.class);
    private final SpringDataCargaDiariaRepository loads = mock(SpringDataCargaDiariaRepository.class);
    private final SpringDataRegistroEntregaRepository deliveries = mock(SpringDataRegistroEntregaRepository.class);
    private final SpringDataSolicitudPaqueteExtraRepository requests = mock(SpringDataSolicitudPaqueteExtraRepository.class);
    private final PasswordEncoder encoder = new AesGcmPasswordEncoder(new CryptoService(KEY));
    private final RepartoService service = new RepartoService(users, companies, rates, loads, deliveries, requests,
            new UserMapper(), encoder, new CryptoService(KEY));

    @Test
    void shouldGenerateUsernameFromNamesNormalizeAccentsAndResolveCollisions() {
        when(users.findByDocumentNumber("12345678Z")).thenReturn(Optional.empty());
        when(users.findByUsername("rodrigomsv")).thenReturn(Optional.empty());
        when(users.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String username = service.crearEmpleado(new EmpleadoForm("Rodrigo Mauricio", "Serrano Vega",
                TipoDocumento.DNI, "12345678Z", RolUsuario.CONDUCTOR));

        assertEquals("rodrigomsv", username);
        verify(users).saveAndFlush(argThat(user -> user.getUsername().equals(username)
                && encoder.matches(username, user.getPassword())
                && user.getRole().equals("CONDUCTOR")
                && user.getStatus() == EstadoUsuario.ACTIVO));
    }

    @Test
    void shouldAppendSequentialCollisionSuffix() {
        UserEntity existing = new UserEntity();
        existing.setUsername("carlospg");
        when(users.findByDocumentNumber("12345678Z")).thenReturn(Optional.empty());
        when(users.findByUsername("carlospg")).thenReturn(Optional.of(existing));
        when(users.findByUsername("carlospg1")).thenReturn(Optional.empty());
        when(users.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals("carlospg1", service.crearEmpleado(new EmpleadoForm("Carlos", "Pérez Gómez",
                TipoDocumento.DNI, "12345678Z", RolUsuario.ANDARIN)));
    }

    @Test
    void shouldIncreaseExpectedLoadWhenExtraPackageIsSubmittedWithoutChangingDeliveredCounts() {
        LocalDate date = LocalDate.of(2026, 12, 3);
        UserEntity driver = activeDriver(8L, "driver");
        EmpresaEntity company = company(3L);
        CargaDiariaAdminEntity load = dailyLoad(date, company, 5, 2, 1);
        when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
        when(companies.findById(3L)).thenReturn(Optional.of(company));
        when(loads.findByFechaAndEmpresaId(date, 3L)).thenReturn(Optional.of(load));

        service.solicitarExtra("driver",
                new SolicitudExtraForm(date, 3L, TipoPaquete.PUDO, "No escaneado"),
                new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff}, "image/jpeg", "etiqueta.jpg");

        assertEquals(5, load.getCantidadAPuerta());
        assertEquals(3, load.getCantidadPudo());
        assertEquals(1, load.getCantidadDobleA());
        verify(loads).save(load);
        verify(deliveries, never()).save(any(RegistroEntregaDiariaEntity.class));
        verify(requests).save(argThat(request -> request.getEstado() == EstadoSolicitudPaquete.PENDIENTE
                && request.getTipoPaquete() == TipoPaquete.PUDO));
    }

    @Test
    void shouldNotChangeDeliveredCountsWhenAnExtraPackageIsApproved() {
        LocalDate date = LocalDate.of(2026, 12, 3);
        EmpresaEntity company = company(3L);
        UserEntity driver = activeDriver(8L, "driver");
        UserEntity admin = activeDriver(1L, "admin");
        SolicitudPaqueteExtraEntity request = new SolicitudPaqueteExtraEntity();
        request.setFecha(date);
        request.setEmpresa(company);
        request.setUsuario(driver);
        request.setTipoPaquete(TipoPaquete.A_PUERTA);
        request.setEstado(EstadoSolicitudPaquete.PENDIENTE);
        CargaDiariaAdminEntity load = dailyLoad(date, company, 6, 2, 1);
        when(requests.findById(44L)).thenReturn(Optional.of(request));
        when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(loads.findByFechaAndEmpresaId(date, 3L)).thenReturn(Optional.of(load));

        service.resolverSolicitud(44L, "admin", true);

        assertEquals(EstadoSolicitudPaquete.APROBADA, request.getEstado());
        assertEquals(6, load.getCantidadAPuerta());
        verify(deliveries, never()).save(any(RegistroEntregaDiariaEntity.class));
    }

    @Test
    void shouldRemoveRejectedExtraPackageFromExpectedLoad() {
        LocalDate date = LocalDate.of(2026, 12, 3);
        EmpresaEntity company = company(3L);
        UserEntity driver = activeDriver(8L, "driver");
        UserEntity admin = activeDriver(1L, "admin");
        SolicitudPaqueteExtraEntity request = new SolicitudPaqueteExtraEntity();
        request.setFecha(date);
        request.setEmpresa(company);
        request.setUsuario(driver);
        request.setTipoPaquete(TipoPaquete.DOBLE_A);
        request.setEstado(EstadoSolicitudPaquete.PENDIENTE);
        CargaDiariaAdminEntity load = dailyLoad(date, company, 6, 2, 2);
        when(requests.findById(45L)).thenReturn(Optional.of(request));
        when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(loads.findByFechaAndEmpresaId(date, 3L)).thenReturn(Optional.of(load));

        service.resolverSolicitud(45L, "admin", false);

        assertEquals(EstadoSolicitudPaquete.RECHAZADA, request.getEstado());
        assertEquals(1, load.getCantidadDobleA());
        verify(loads).save(load);
        verify(deliveries, never()).save(any(RegistroEntregaDiariaEntity.class));
    }

    @Test
    void shouldAllowDriverToReportFewerPackagesThanApprovedExtras() {
        LocalDate date = LocalDate.of(2026, 12, 3);
        UserEntity driver = activeDriver(8L, "driver");
        EmpresaEntity company = company(3L);
        TarifaEmpresaEntity currentRates = ratesFor(company);
        RegistroEntregaDiariaEntity delivery = new RegistroEntregaDiariaEntity();
        delivery.setUsuario(driver);
        when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
        when(companies.findById(3L)).thenReturn(Optional.of(company));
        when(rates.findByEmpresaId(3L)).thenReturn(Optional.of(currentRates));
        when(deliveries.findAllByFechaAndEmpresaId(date, 3L)).thenReturn(List.of(delivery));

        service.guardarEntrega("driver", new EntregaDiariaForm(date, 3L, 0, 0, 0, 0));

        verify(deliveries).save(argThat(saved -> saved.getCantidadAPuerta() == 0
                && saved.getCantidadPudo() == 0 && saved.getCantidadDobleA() == 0));
        verify(requests, never()).countByFechaAndUsuarioIdAndEmpresaIdAndTipoPaqueteAndEstado(
                org.mockito.ArgumentMatchers.any(LocalDate.class), org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any(TipoPaquete.class),
                org.mockito.ArgumentMatchers.any(EstadoSolicitudPaquete.class));
    }

    @Test
    void shouldFreezeRoleSpecificTariffsWhenDeliveryIsFirstCreated() {
        UserEntity driver = new UserEntity();
        driver.setId(8L);
        driver.setUsername("driver");
        driver.setRole("CONDUCTOR");
        driver.setStatus(EstadoUsuario.ACTIVO);
        EmpresaEntity company = new EmpresaEntity();
        company.setId(3L);
        company.setNombre("Empresa");

        TarifasIngresoEmbeddable income = new TarifasIngresoEmbeddable();
        income.setAPuerta(new BigDecimal("1.20"));
        income.setPudo(new BigDecimal("0.30"));
        income.setDobleA(new BigDecimal("0.40"));
        TarifasPagoEmbeddable conductorPay = new TarifasPagoEmbeddable();
        conductorPay.setAPuerta(new BigDecimal("0.70"));
        conductorPay.setPudo(BigDecimal.ZERO);
        conductorPay.setDobleA(new BigDecimal("0.70"));
        TarifasPagoEmbeddable walkerPay = new TarifasPagoEmbeddable();
        walkerPay.setAPuerta(new BigDecimal("0.80"));
        walkerPay.setPudo(BigDecimal.ZERO);
        walkerPay.setDobleA(new BigDecimal("0.80"));
        TarifaEmpresaEntity currentRates = new TarifaEmpresaEntity();
        currentRates.setEmpresa(company);
        currentRates.setTarifasIngreso(income);
        currentRates.setTarifasPagoConductor(conductorPay);
        currentRates.setTarifasPagoAndarin(walkerPay);

        when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
        when(companies.findById(3L)).thenReturn(Optional.of(company));
        when(rates.findByEmpresaId(3L)).thenReturn(Optional.of(currentRates));
        when(deliveries.findAllByFechaAndEmpresaId(any(LocalDate.class), any(Long.class))).thenReturn(List.of());
        when(deliveries.save(any(RegistroEntregaDiariaEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.guardarEntrega("driver", new EntregaDiariaForm(LocalDate.of(2026, 12, 2), 3L,
                2, 1, 3, 0));

        verify(deliveries).save(argThat(delivery -> delivery.getRolTarifaAplicada() == RolUsuario.CONDUCTOR
                && delivery.getTarifasIngresoAplicadas().getAPuerta().compareTo(new BigDecimal("1.20")) == 0
                && delivery.getTarifasPagoAplicadas().getAPuerta().compareTo(new BigDecimal("0.70")) == 0
                && delivery.getTarifasPagoAplicadas().getDobleA().compareTo(new BigDecimal("0.70")) == 0
                && delivery.getCantidadAPuerta() == 2 && delivery.getCantidadPudo() == 1
                && delivery.getCantidadDobleA() == 3));
    }

    private UserEntity activeDriver(Long id, String username) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setUsername(username);
        user.setRole(username.equals("admin") ? "ADMIN" : "CONDUCTOR");
        user.setStatus(EstadoUsuario.ACTIVO);
        return user;
    }

    private EmpresaEntity company(Long id) {
        EmpresaEntity company = new EmpresaEntity();
        company.setId(id);
        company.setNombre("Empresa");
        return company;
    }

    private CargaDiariaAdminEntity dailyLoad(LocalDate date, EmpresaEntity company,
                                             int door, int pudo, int doubleA) {
        CargaDiariaAdminEntity load = new CargaDiariaAdminEntity();
        load.setFecha(date);
        load.setEmpresa(company);
        load.setCantidadAPuerta(door);
        load.setCantidadPudo(pudo);
        load.setCantidadDobleA(doubleA);
        return load;
    }

    private TarifaEmpresaEntity ratesFor(EmpresaEntity company) {
        TarifasIngresoEmbeddable income = new TarifasIngresoEmbeddable();
        income.setAPuerta(BigDecimal.ONE);
        income.setPudo(BigDecimal.ONE);
        income.setDobleA(BigDecimal.ONE);
        TarifasPagoEmbeddable payment = new TarifasPagoEmbeddable();
        payment.setAPuerta(BigDecimal.ONE);
        payment.setPudo(BigDecimal.ONE);
        payment.setDobleA(BigDecimal.ONE);
        TarifaEmpresaEntity rates = new TarifaEmpresaEntity();
        rates.setEmpresa(company);
        rates.setTarifasIngreso(income);
        rates.setTarifasPagoConductor(payment);
        rates.setTarifasPagoAndarin(payment);
        return rates;
    }
}
