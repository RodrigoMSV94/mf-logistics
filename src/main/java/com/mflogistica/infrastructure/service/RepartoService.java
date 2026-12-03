package com.mflogistica.infrastructure.service;

import com.mflogistica.application.dto.CargaDiariaForm;
import com.mflogistica.application.dto.CuadreEmpresaDto;
import com.mflogistica.application.dto.EmpleadoForm;
import com.mflogistica.application.dto.EmpresaForm;
import com.mflogistica.application.dto.EntregaDiariaForm;
import com.mflogistica.application.dto.MesEmpleadoDto;
import com.mflogistica.application.dto.ResumenEmpleadoDto;
import com.mflogistica.application.dto.ResumenFinancieroDto;
import com.mflogistica.application.dto.SolicitudExtraForm;
import com.mflogistica.application.dto.TarifaEmpresaForm;
import com.mflogistica.domain.model.EstadoSolicitudPaquete;
import com.mflogistica.domain.model.EstadoUsuario;
import com.mflogistica.domain.model.RolUsuario;
import com.mflogistica.domain.model.TipoPaquete;
import com.mflogistica.domain.model.User;
import com.mflogistica.infrastructure.persistence.entity.CargaDiariaAdminEntity;
import com.mflogistica.infrastructure.persistence.entity.EmpresaEntity;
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
import com.mflogistica.infrastructure.security.CryptoService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class RepartoService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final SpringDataUserRepository users;
    private final SpringDataEmpresaRepository empresas;
    private final SpringDataTarifaEmpresaRepository tarifas;
    private final SpringDataCargaDiariaRepository cargas;
    private final SpringDataRegistroEntregaRepository entregas;
    private final SpringDataSolicitudPaqueteExtraRepository solicitudes;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final CryptoService cryptoService;

    public RepartoService(SpringDataUserRepository users, SpringDataEmpresaRepository empresas,
                          SpringDataTarifaEmpresaRepository tarifas, SpringDataCargaDiariaRepository cargas,
                          SpringDataRegistroEntregaRepository entregas,
                          SpringDataSolicitudPaqueteExtraRepository solicitudes, UserMapper userMapper,
                          PasswordEncoder passwordEncoder, CryptoService cryptoService) {
        this.users = users;
        this.empresas = empresas;
        this.tarifas = tarifas;
        this.cargas = cargas;
        this.entregas = entregas;
        this.solicitudes = solicitudes;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.cryptoService = cryptoService;
    }

    @Transactional(readOnly = true)
    public List<User> empleados() {
        return users.findAllByOrderByFullNameAsc().stream().map(userMapper::toDomain).toList();
    }

    public String crearEmpleado(EmpleadoForm form) {
        String documentNumber = form.numeroDocumento().trim().toUpperCase(Locale.ROOT);
        if (users.findByDocumentNumber(documentNumber).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese documento.");
        }
        String base = nombreUsuarioBase(form.nombres(), form.apellidos());
        int suffix = 0;
        while (true) {
            String username = suffix == 0 ? base : base + suffix;
            suffix++;
            if (users.findByUsername(username).isPresent()) {
                continue;
            }
            User user = new User(null, username, passwordEncoder.encode(username),
                    form.nombres().trim() + " " + form.apellidos().trim(), form.rol().name(),
                    form.nombres().trim(), form.apellidos().trim(), form.tipoDocumento().name(),
                    documentNumber, EstadoUsuario.ACTIVO.name());
            try {
                users.saveAndFlush(userMapper.toEntity(user));
                return username;
            } catch (DataIntegrityViolationException exception) {
                if (users.findByDocumentNumber(documentNumber).isPresent()) {
                    throw new IllegalArgumentException("Ya existe un usuario con ese documento.", exception);
                }
                if (users.findByUsername(username).isEmpty()) {
                    throw exception;
                }
            }
        }
    }

    private String nombreUsuarioBase(String nombres, String apellidos) {
        List<String> firstNames = words(nombres);
        List<String> lastNames = words(apellidos);
        if (firstNames.isEmpty() || lastNames.isEmpty()) {
            throw new IllegalArgumentException("Nombres y apellidos deben contener al menos una palabra.");
        }
        StringBuilder username = new StringBuilder(normalize(firstNames.getFirst()));
        for (int i = 1; i < firstNames.size(); i++) {
            username.append(initial(firstNames.get(i)));
        }
        for (int i = 0; i < Math.min(2, lastNames.size()); i++) {
            username.append(initial(lastNames.get(i)));
        }
        return username.toString();
    }

    private List<String> words(String value) {
        return List.of(value.trim().split("\\s+"));
    }

    private String initial(String value) {
        String normalized = normalize(value);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Los nombres contienen caracteres no válidos.");
        }
        return normalized.substring(0, 1);
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    @Transactional
    public void cambiarEstadoEmpleado(Long id) {
        UserEntity user = users.findById(id).orElseThrow(() -> new NoSuchElementException("Empleado no encontrado."));
        user.setStatus(user.getStatus() == EstadoUsuario.ACTIVO ? EstadoUsuario.INACTIVO : EstadoUsuario.ACTIVO);
    }

    @Transactional
    public void resetearClaveEmpleado(Long id) {
        UserEntity user = users.findById(id).orElseThrow(() -> new NoSuchElementException("Empleado no encontrado."));
        user.setPassword(passwordEncoder.encode(user.getUsername()));
    }

    @Transactional(readOnly = true)
    public String verClaveEmpleado(Long id) {
        UserEntity user = users.findById(id).orElseThrow(() -> new NoSuchElementException("Empleado no encontrado."));
        if (!user.getPassword().startsWith("aesgcm:v1:")) {
            throw new IllegalStateException("La contraseña heredada no se puede descifrar; restablécela para migrarla a AES-GCM.");
        }
        return cryptoService.decrypt(user.getPassword());
    }

    @Transactional(readOnly = true)
    public List<EmpresaEntity> empresas() {
        return empresas.findAllByOrderByNombreAsc();
    }

    @Transactional
    public void guardarEmpresa(EmpresaForm form) {
        EmpresaEntity empresa = form.id() == null
                ? new EmpresaEntity()
                : empresas.findById(form.id()).orElseThrow(() -> new NoSuchElementException("Empresa no encontrada."));
        empresa.setNombre(form.nombre().trim());
        empresa.setActiva(form.activa());
        empresas.save(empresa);
    }

    @Transactional
    public void guardarTarifas(TarifaEmpresaForm form) {
        EmpresaEntity empresa = empresas.findById(form.empresaId())
                .orElseThrow(() -> new NoSuchElementException("Empresa no encontrada."));
        TarifaEmpresaEntity tarifa = tarifas.findByEmpresaId(empresa.getId()).orElseGet(TarifaEmpresaEntity::new);
        tarifa.setEmpresa(empresa);
        TarifasIngresoEmbeddable ingreso = new TarifasIngresoEmbeddable();
        ingreso.setAPuerta(form.ingresoAPuerta());
        ingreso.setPudo(form.ingresoPudo());
        ingreso.setDobleA(form.ingresoDobleA());
        tarifa.setTarifasIngreso(ingreso);
        tarifa.setTarifasPagoConductor(pago(form.pagoConductorAPuerta(), form.pagoConductorPudo(),
                form.pagoConductorDobleA()));
        tarifa.setTarifasPagoAndarin(pago(form.pagoAndarinAPuerta(), form.pagoAndarinPudo(),
                form.pagoAndarinDobleA()));
        tarifas.save(tarifa);
    }

    private TarifasPagoEmbeddable pago(BigDecimal aPuerta, BigDecimal pudo, BigDecimal dobleA) {
        TarifasPagoEmbeddable pago = new TarifasPagoEmbeddable();
        pago.setAPuerta(aPuerta);
        pago.setPudo(pudo);
        pago.setDobleA(dobleA);
        return pago;
    }

    @Transactional(readOnly = true)
    public List<TarifaEmpresaEntity> tarifasActuales() {
        return tarifas.findAll();
    }

    @Transactional
    public void guardarCarga(CargaDiariaForm form) {
        EmpresaEntity empresa = empresas.findById(form.empresaId())
                .orElseThrow(() -> new NoSuchElementException("Empresa no encontrada."));
        CargaDiariaAdminEntity carga = cargas.findByFechaAndEmpresaId(form.fecha(), empresa.getId())
                .orElseGet(() -> nuevaCarga(form.fecha(), empresa));
        carga.setCantidadAPuerta(form.cantidadAPuerta());
        carga.setCantidadPudo(form.cantidadPudo());
        carga.setCantidadDobleA(form.cantidadDobleA());
        cargas.save(carga);
    }

    private CargaDiariaAdminEntity nuevaCarga(LocalDate fecha, EmpresaEntity empresa) {
        TarifaEmpresaEntity rates = tarifaObligatoria(empresa.getId());
        CargaDiariaAdminEntity carga = new CargaDiariaAdminEntity();
        carga.setFecha(fecha);
        carga.setEmpresa(empresa);
        carga.setTarifasIngresoAplicadas(copyIngreso(rates.getTarifasIngreso()));
        carga.setTarifasPagoConductorAplicadas(copyPago(rates.getTarifasPagoConductor()));
        carga.setTarifasPagoAndarinAplicadas(copyPago(rates.getTarifasPagoAndarin()));
        return carga;
    }

    @Transactional(readOnly = true)
    public List<CargaDiariaAdminEntity> cargasDe(LocalDate fecha) {
        return cargas.findAllByFechaOrderByEmpresaNombreAsc(fecha);
    }

    @Transactional
    public void guardarEntrega(String username, EntregaDiariaForm form) {
        UserEntity user = usuarioActivo(username);
        RolUsuario role = rol(user);
        EmpresaEntity empresa = empresas.findById(form.empresaId())
                .orElseThrow(() -> new NoSuchElementException("Empresa no encontrada."));
        TarifaEmpresaEntity rates = tarifaObligatoria(empresa.getId());
        RegistroEntregaDiariaEntity entrega = entregas.findAllByFechaAndEmpresaId(form.fecha(), empresa.getId())
                .stream().filter(item -> item.getUsuario().getId().equals(user.getId()))
                .findFirst().orElseGet(() -> nuevaEntrega(form.fecha(), user, empresa, role, rates));
        entrega.setCantidadAPuerta(form.cantidadAPuerta());
        entrega.setCantidadPudo(form.cantidadPudo());
        entrega.setCantidadDobleA(form.cantidadDobleA());
        entrega.setCantidadIncidencias(form.cantidadIncidencias());
        entregas.save(entrega);
    }

    private RegistroEntregaDiariaEntity nuevaEntrega(LocalDate fecha, UserEntity user, EmpresaEntity empresa,
                                                       RolUsuario role, TarifaEmpresaEntity rates) {
        RegistroEntregaDiariaEntity entrega = new RegistroEntregaDiariaEntity();
        entrega.setFecha(fecha);
        entrega.setUsuario(user);
        entrega.setEmpresa(empresa);
        entrega.setRolTarifaAplicada(role);
        entrega.setTarifasIngresoAplicadas(copyIngreso(rates.getTarifasIngreso()));
        entrega.setTarifasPagoAplicadas(copyPago(role == RolUsuario.CONDUCTOR
                ? rates.getTarifasPagoConductor() : rates.getTarifasPagoAndarin()));
        return entrega;
    }

    @Transactional
    public void solicitarExtra(String username, SolicitudExtraForm form, byte[] foto,
                               String contentType, String nombreArchivo) {
        UserEntity user = usuarioActivo(username);
        if (foto == null || foto.length == 0 || foto.length > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("Adjunta una fotografía válida de hasta 10 MB.");
        }
        if (!esImagenValida(foto, contentType)) {
            throw new IllegalArgumentException("La evidencia debe ser una imagen JPG, PNG o WebP válida.");
        }
        EmpresaEntity empresa = empresas.findById(form.empresaId())
                .orElseThrow(() -> new NoSuchElementException("Empresa no encontrada."));
        SolicitudPaqueteExtraEntity request = new SolicitudPaqueteExtraEntity();
        request.setFecha(form.fecha());
        request.setUsuario(user);
        request.setEmpresa(empresa);
        request.setTipoPaquete(form.tipoPaquete());
        request.setObservacion(form.observacion());
        request.setFoto(foto);
        request.setContentType(contentType.toLowerCase(Locale.ROOT));
        request.setNombreArchivo(nombreArchivoSeguro(nombreArchivo));
        request.setEstado(EstadoSolicitudPaquete.PENDIENTE);
        solicitudes.save(request);
        aplicarPaqueteEsperado(request);
    }

    private String nombreArchivoSeguro(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "evidencia";
        }
        String basename = fileName.replace('\\', '/');
        basename = basename.substring(basename.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}]", "").trim();
        if (basename.isBlank()) {
            return "evidencia";
        }
        return basename.length() > 255 ? basename.substring(basename.length() - 255) : basename;
    }

    private boolean esImagenValida(byte[] bytes, String contentType) {
        if (contentType == null) {
            return false;
        }
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8;
            case "image/png" -> bytes.length >= 8 && (bytes[0] & 0xff) == 0x89
                    && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47;
            case "image/webp" -> bytes.length >= 12 && bytes[0] == 0x52 && bytes[1] == 0x49
                    && bytes[2] == 0x46 && bytes[3] == 0x46
                    && bytes[8] == 0x57 && bytes[9] == 0x45 && bytes[10] == 0x42 && bytes[11] == 0x50;
            default -> false;
        };
    }

    @Transactional(readOnly = true)
    public List<SolicitudPaqueteExtraEntity> solicitudesPendientes() {
        return solicitudes.findAllByEstadoOrderByFechaAsc(EstadoSolicitudPaquete.PENDIENTE);
    }

    @Transactional(readOnly = true)
    public SolicitudPaqueteExtraEntity solicitud(Long id) {
        return solicitudes.findById(id).orElseThrow(() -> new NoSuchElementException("Solicitud no encontrada."));
    }

    @Transactional
    public void resolverSolicitud(Long requestId, String adminUsername, boolean aprobar) {
        SolicitudPaqueteExtraEntity request = solicitudes.findById(requestId)
                .orElseThrow(() -> new NoSuchElementException("Solicitud no encontrada."));
        if (request.getEstado() != EstadoSolicitudPaquete.PENDIENTE) {
            throw new IllegalStateException("La solicitud ya fue revisada.");
        }
        UserEntity admin = users.findByUsername(adminUsername)
                .orElseThrow(() -> new NoSuchElementException("Administrador no encontrado."));
        request.setEstado(aprobar ? EstadoSolicitudPaquete.APROBADA : EstadoSolicitudPaquete.RECHAZADA);
        request.setFechaRevision(OffsetDateTime.now());
        request.setRevisadoPor(admin);
        if (!aprobar) {
            retirarPaqueteEsperado(request);
        }
        solicitudes.save(request);
    }

    private void aplicarPaqueteEsperado(SolicitudPaqueteExtraEntity request) {
        EmpresaEntity empresa = request.getEmpresa();
        LocalDate date = request.getFecha();
        CargaDiariaAdminEntity carga = cargas.findByFechaAndEmpresaId(date, empresa.getId())
                .orElseGet(() -> nuevaCarga(date, empresa));
        incrementar(carga, request.getTipoPaquete());
        cargas.save(carga);
    }

    private void retirarPaqueteEsperado(SolicitudPaqueteExtraEntity request) {
        CargaDiariaAdminEntity carga = cargas.findByFechaAndEmpresaId(
                        request.getFecha(), request.getEmpresa().getId())
                .orElseThrow(() -> new IllegalStateException("No se encontró la carga asociada a la solicitud."));
        switch (request.getTipoPaquete()) {
            case A_PUERTA -> {
                if (carga.getCantidadAPuerta() == 0) {
                    throw new IllegalStateException("No se puede retirar el paquete del esperado: cantidad a puerta ya es cero.");
                }
                carga.setCantidadAPuerta(carga.getCantidadAPuerta() - 1);
            }
            case PUDO -> {
                if (carga.getCantidadPudo() == 0) {
                    throw new IllegalStateException("No se puede retirar el paquete del esperado: cantidad PUDO ya es cero.");
                }
                carga.setCantidadPudo(carga.getCantidadPudo() - 1);
            }
            case DOBLE_A -> {
                if (carga.getCantidadDobleA() == 0) {
                    throw new IllegalStateException("No se puede retirar el paquete del esperado: cantidad Doble A ya es cero.");
                }
                carga.setCantidadDobleA(carga.getCantidadDobleA() - 1);
            }
        }
        cargas.save(carga);
    }

    private void incrementar(CargaDiariaAdminEntity carga, TipoPaquete type) {
        switch (type) {
            case A_PUERTA -> carga.setCantidadAPuerta(carga.getCantidadAPuerta() + 1);
            case PUDO -> carga.setCantidadPudo(carga.getCantidadPudo() + 1);
            case DOBLE_A -> carga.setCantidadDobleA(carga.getCantidadDobleA() + 1);
        }
    }

    @Transactional(readOnly = true)
    public List<RegistroEntregaDiariaEntity> entregasEmpleado(String username, LocalDate desde, LocalDate hasta) {
        UserEntity user = users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado."));
        return entregas.findByUsuarioIdAndFechaBetweenOrderByFechaDesc(user.getId(), desde, hasta);
    }

    @Transactional(readOnly = true)
    public List<SolicitudPaqueteExtraEntity> solicitudesEmpleado(String username) {
        UserEntity user = users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado."));
        return solicitudes.findAllByUsuarioIdOrderByFechaDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public List<RegistroEntregaDiariaEntity> entregasDelDia(LocalDate fecha) {
        return entregas.findAllByFechaWithAssociations(fecha);
    }

    @Transactional(readOnly = true)
    public List<CuadreEmpresaDto> cuadre(LocalDate fecha) {
        List<CargaDiariaAdminEntity> dayLoads = cargas.findAllByFechaOrderByEmpresaNombreAsc(fecha);
        Map<Long, CargaDiariaAdminEntity> loadsByCompany = new HashMap<>();
        dayLoads.forEach(load -> loadsByCompany.put(load.getEmpresa().getId(), load));
        Map<Long, List<RegistroEntregaDiariaEntity>> deliveries = new HashMap<>();
        entregas.findAllByFechaWithAssociations(fecha).forEach(item ->
                deliveries.computeIfAbsent(item.getEmpresa().getId(), ignored -> new ArrayList<>()).add(item));
        List<CuadreEmpresaDto> result = new ArrayList<>();
        for (EmpresaEntity company : empresas.findAllByOrderByNombreAsc()) {
            CargaDiariaAdminEntity load = loadsByCompany.get(company.getId());
            List<RegistroEntregaDiariaEntity> rows = deliveries.getOrDefault(company.getId(), List.of());
            int expectedDoor = load == null ? 0 : load.getCantidadAPuerta();
            int expectedPudo = load == null ? 0 : load.getCantidadPudo();
            int expectedDouble = load == null ? 0 : load.getCantidadDobleA();
            int deliveredDoor = rows.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadAPuerta).sum();
            int deliveredPudo = rows.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadPudo).sum();
            int deliveredDouble = rows.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadDobleA).sum();
            int difference = expectedDoor + expectedPudo + expectedDouble
                    - deliveredDoor - deliveredPudo - deliveredDouble;
            result.add(new CuadreEmpresaDto(company.getNombre(), expectedDoor, deliveredDoor,
                    expectedPudo, deliveredPudo, expectedDouble, deliveredDouble, difference));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public long solicitudesPendientesCount() {
        return solicitudes.countByEstado(EstadoSolicitudPaquete.PENDIENTE);
    }

    @Transactional(readOnly = true)
    public List<ResumenFinancieroDto> rentabilidad(LocalDate desde, LocalDate hasta) {
        Map<Long, List<RegistroEntregaDiariaEntity>> grouped = new HashMap<>();
        entregas.findByFechaBetween(desde, hasta).forEach(item ->
                grouped.computeIfAbsent(item.getEmpresa().getId(), ignored -> new ArrayList<>()).add(item));
        List<ResumenFinancieroDto> result = new ArrayList<>();
        for (EmpresaEntity company : empresas.findAllByOrderByNombreAsc()) {
            List<RegistroEntregaDiariaEntity> entries = grouped.getOrDefault(company.getId(), List.of());
            int aPuerta = entries.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadAPuerta).sum();
            int pudo = entries.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadPudo).sum();
            int dobleA = entries.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadDobleA).sum();
            BigDecimal income = entries.stream().map(this::ingreso).reduce(ZERO, BigDecimal::add);
            BigDecimal cost = entries.stream().map(this::coste).reduce(ZERO, BigDecimal::add);
            BigDecimal margin = income.subtract(cost);
            BigDecimal profitability = income.signum() == 0 ? ZERO
                    : margin.multiply(new BigDecimal("100")).divide(income, 2, RoundingMode.HALF_UP);
            result.add(new ResumenFinancieroDto(company.getId(), company.getNombre(),
                    aPuerta, pudo, dobleA, income, cost, margin, profitability));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ResumenFinancieroDto rentabilidadEmpresa(Long empresaId, LocalDate desde, LocalDate hasta) {
        return rentabilidad(desde, hasta).stream()
                .filter(row -> row.empresaId().equals(empresaId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Empresa no encontrada."));
    }

    @Transactional(readOnly = true)
    public List<ResumenEmpleadoDto> ranking(LocalDate desde, LocalDate hasta) {
        Map<Long, List<RegistroEntregaDiariaEntity>> grouped = new HashMap<>();
        entregas.findByFechaBetween(desde, hasta).forEach(item ->
                grouped.computeIfAbsent(item.getUsuario().getId(), ignored -> new ArrayList<>()).add(item));
        return grouped.entrySet().stream().map(entry -> {
            List<RegistroEntregaDiariaEntity> rows = entry.getValue();
            UserEntity user = rows.getFirst().getUsuario();
            return new ResumenEmpleadoDto(user.getId(), user.getFullName(), rol(user).name(),
                    rows.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadAPuerta).sum(),
                    rows.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadPudo).sum(),
                    rows.stream().mapToInt(RegistroEntregaDiariaEntity::getCantidadDobleA).sum(),
                    rows.stream().map(this::pago).reduce(ZERO, BigDecimal::add));
        }).sorted(Comparator.comparingInt((ResumenEmpleadoDto row) ->
                row.cantidadAPuerta() + row.cantidadPudo() + row.cantidadDobleA()).reversed()).toList();
    }

    @Transactional(readOnly = true)
    public User empleado(Long id) {
        return users.findById(id).map(userMapper::toDomain)
                .orElseThrow(() -> new NoSuchElementException("Empleado no encontrado."));
    }

    @Transactional(readOnly = true)
    public List<MesEmpleadoDto> historialEmpleado(Long usuarioId, YearMonth ultimoMes) {
        UserEntity user = users.findById(usuarioId)
                .orElseThrow(() -> new NoSuchElementException("Empleado no encontrado."));
        YearMonth primerMes = ultimoMes.minusMonths(11);
        Map<YearMonth, List<RegistroEntregaDiariaEntity>> entriesByMonth = new HashMap<>();
        entregas.findByUsuarioIdAndFechaBetweenOrderByFechaDesc(user.getId(),
                        primerMes.atDay(1), ultimoMes.atEndOfMonth())
                .forEach(row -> entriesByMonth.computeIfAbsent(YearMonth.from(row.getFecha()),
                        ignored -> new ArrayList<>()).add(row));
        List<MesEmpleadoDto> history = new ArrayList<>();
        for (YearMonth month = ultimoMes; !month.isBefore(primerMes); month = month.minusMonths(1)) {
            List<RegistroEntregaDiariaEntity> rows = entriesByMonth.getOrDefault(month, List.of());
            int packages = rows.stream().mapToInt(row ->
                    row.getCantidadAPuerta() + row.getCantidadPudo() + row.getCantidadDobleA()).sum();
            BigDecimal earned = rows.stream().map(this::pago).reduce(ZERO, BigDecimal::add);
            history.add(new MesEmpleadoDto(month, packages, earned));
        }
        return List.copyOf(history);
    }

    private BigDecimal ingreso(RegistroEntregaDiariaEntity row) {
        return precio(row.getCantidadAPuerta(), row.getTarifasIngresoAplicadas().getAPuerta())
                .add(precio(row.getCantidadPudo(), row.getTarifasIngresoAplicadas().getPudo()))
                .add(precio(row.getCantidadDobleA(), row.getTarifasIngresoAplicadas().getDobleA()));
    }

    private BigDecimal coste(RegistroEntregaDiariaEntity row) {
        return precio(row.getCantidadAPuerta(), row.getTarifasPagoAplicadas().getAPuerta())
                .add(precio(row.getCantidadPudo(), row.getTarifasPagoAplicadas().getPudo()))
                .add(precio(row.getCantidadDobleA(), row.getTarifasPagoAplicadas().getDobleA()));
    }

    private BigDecimal pago(RegistroEntregaDiariaEntity row) {
        return coste(row);
    }

    private BigDecimal precio(int quantity, BigDecimal unitPrice) {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    private UserEntity usuarioActivo(String username) {
        UserEntity user = users.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado."));
        if (user.getStatus() != EstadoUsuario.ACTIVO) {
            throw new IllegalStateException("El usuario no está activo.");
        }
        return user;
    }

    private RolUsuario rol(UserEntity user) {
        String role = user.getRole().replaceFirst("^ROLE_", "");
        return RolUsuario.valueOf(role);
    }

    private TarifaEmpresaEntity tarifaObligatoria(Long empresaId) {
        return tarifas.findByEmpresaId(empresaId)
                .orElseThrow(() -> new IllegalStateException("La empresa todavía no tiene tarifas configuradas."));
    }

    private TarifasIngresoEmbeddable copyIngreso(TarifasIngresoEmbeddable source) {
        TarifasIngresoEmbeddable copy = new TarifasIngresoEmbeddable();
        copy.setAPuerta(source.getAPuerta());
        copy.setPudo(source.getPudo());
        copy.setDobleA(source.getDobleA());
        return copy;
    }

    private TarifasPagoEmbeddable copyPago(TarifasPagoEmbeddable source) {
        return pago(source.getAPuerta(), source.getPudo(), source.getDobleA());
    }
}
