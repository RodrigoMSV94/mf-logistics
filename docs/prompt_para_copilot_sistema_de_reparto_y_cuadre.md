# Prompt Técnico: Sistema de Gestión Logística, Cuadre Diario y Liquidación de Reparto

Actúa como un Arquitecto de Software Senior especialista en el ecosistema **Java + Spring Boot**. Necesito que desarrolles una aplicación web monolítica completa, limpia, escalable y lista para producción destinada a la gestión operativa, cuadre diario de paquetería y cálculo de rentabilidad/liquidaciones de una empresa de logística de última milla en España.

## 1. Stack Tecnológico Obligatorio

* **Lenguaje:** Java 17 o 21.
* **Framework Backend:** Spring Boot 3.x (Spring Web, Spring Data JPA, Spring Security, Spring Validation).
* **Base de Datos:** PostgreSQL (esquema relacional normalizado, manejo estricto de moneda con `BigDecimal` / `NUMERIC(10,2)`).
* **Motor de Plantillas / Frontend:** Thymeleaf + Bootstrap 5 + Bootstrap Icons (diseño moderno, limpio y *responsive* pensado tanto para escritorio en oficina como móvil para repartidores).
* **Almacenamiento de Evidencias:** Almacenamiento directo en **PostgreSQL** (`BYTEA` / `@Lob` junto con `contentType` y `nombreArchivo`) para las fotos de paquetes no escaneados, expuestas mediante un endpoint controlado en Spring MVC (`GET /evidencias/imagen/{id}`) sin depender de rutas locales del servidor.

## 2. Arquitectura de Roles y Seguridad (Spring Security)

El sistema contará con autenticación basada en sesión/formulario y **3 roles de usuario** bien diferenciados:

1. **`ADMIN` (Administrador / Jefe):**
   * Acceso total a todos los módulos: Gestión de Usuarios (incluyendo visualización/desencriptado y gestión de claves), Empresas Logísticas, Matriz de Tarifas, Registro y Edición del Escaneo Diario, Bandeja de Aprobación de Paquetes Extra, Cuadre Diario/Mensual, Liquidaciones (Acumulados), Facturación/Rentabilidad y Dashboards/Rankings.
2. **`CONDUCTOR` (Repartidor en vehículo):**
   * Acceso restringido exclusivamente al portal operativo de reparto:
     * Formulario diario para registrar sus entregas realizadas (desglosadas por empresa y tipo de paquete).
     * Formulario para solicitar la incorporación de un paquete no escaneado adjuntando fotografía obligatoria.
     * Consulta de su propio historial diario/mensual y acumulado generado.
     * Cambio de contraseña propia.
3. **`ANDARIN` (Repartidor a pie):**
   * Mismos permisos de interfaz que `CONDUCTOR`, pero diferenciado en base de datos para aplicar sus propias tarifas de pago.

## 3. Reglas de Negocio y Módulos Funcionales

### A. Gestión de Usuarios y Generación Automática de Credenciales

* **Campos del Usuario:**
  * Nombres (ej. `Rodrigo Mauricio` o `Carlos`)
  * Apellidos (ej. `Serrano Vega` o `Pérez Gómez`)
  * Tipo de Documento (Estándar España: `DNI`, `NIE`, `PASAPORTE`)
  * Número de Documento (único, con validación básica de formato)
  * Rol (`ADMIN`, `CONDUCTOR`, `ANDARIN`)
  * Estado (`ACTIVO` / `INACTIVO` - baja lógica)
  * `username` (autogenerado y único)
  * `password` (almacenado **encriptado** en base de datos mediante **cifrado simétrico reversible AES-256 / `AES/GCM/NoPadding`** con clave secreta configurada en `application.properties`, integrado con un `PasswordEncoder` personalizado en Spring Security).

* **Cifrado y Desencriptado de Contraseña (Requisito Clave):**
  * La contraseña nunca se guarda en texto plano en PostgreSQL; siempre se persiste encriptada con AES-256.
  * El sistema debe incluir un servicio `CryptoService` con métodos `encrypt(String plainText)` y `decrypt(String cipherText)`.
  * Desde el panel de gestión de usuarios o la ficha de empleado, el `ADMIN` dispone de una acción/botón **"Ver Contraseña"** que invoca el desencriptado en servidor y le muestra la clave actual del empleado en texto legible.

* **Regla de Autogeneración de `username` y `password` inicial:**
  * Se construye concatenando el **primer nombre completo en minúsculas** + **inicial del segundo nombre (si tiene)** + **inicial del primer apellido** + **inicial del segundo apellido (si tiene)**, eliminando tildes, eñes normalizadas o caracteres especiales y espacios.
  * *Ejemplo 1:* `"Rodrigo Mauricio Serrano Vega"` -> `rodrigomsv`.
  * *Ejemplo 2 (un solo nombre):* `"Carlos Pérez Gómez"` -> `carlospg`.
  * **Manejo de colisiones:** Si el `username` generado ya existe en base de datos, añadir un número secuencial empezando en `1` (`rodrigomsv1`, `rodrigomsv2`, etc.) hasta garantizar unicidad.
  * La contraseña inicial será idéntica al `username` final generado (almacenada encriptada con AES).

* **Cambio de Contraseña:**
  * Todos los usuarios disponen de una vista para cambiar su contraseña (encriptando la nueva clave con AES). El `ADMIN` también puede modificarla o resetearla desde la gestión de usuarios.

### B. Catálogo de Empresas Logísticas y Tipos de Paquete

* **Empresas:** CRUD de empresas clientes (ej. *Coscútin, Blandes*, etc.).
* **Tipos de Paquete (Enum `TipoPaquete`):** Existen exactamente **3 categorías individuales (no agrupadas)**:
  1. `A_PUERTA`: Entrega estándar en domicilio del cliente (1 paquete = 1 unidad).
  2. `PUDO`: Entrega en punto de recogida / conveniencia (locutorio, librería, tienda) (1 paquete = 1 unidad).
  3. `DOBLE_A`: Paquete adicional/duplicado (1 paquete = 1 unidad).
  * **Regla de conteo simple (No agrupado):** Tanto el administrador como el repartidor registran **únicamente la cantidad exacta de paquetes individuales** por cada categoría (`cantidadAPuerta`, `cantidadPudo`, `cantidadDobleA`), sin lógica de agrupación ni escalado de precios por primer/segundo paquete. Cada categoría multiplica directamente su cantidad por su tarifa unitaria configurada.

### C. Matriz Tarifaria e Historial Inmutable de Precios

El administrador debe disponer de una sección de configuración de tarifas donde, **por cada Empresa**, pueda definir:

1. **Tarifa de Ingreso Unitaria (Lo que cobra el negocio a la empresa cliente por cada paquete individual):**
   * Precio unitario por paquete `A_PUERTA` (ej. `1.20 €`).
   * Precio unitario por paquete `PUDO` (ej. `0.30 €`).
   * Precio unitario por paquete `DOBLE_A` (ej. `0.30 €`).

2. **Tarifa de Pago Unitaria al Empleado (Estandarizada por Rol por cada paquete individual):**
   * Para rol `CONDUCTOR`: Precio por `A_PUERTA` (ej. `0.70 €`), precio por `DOBLE_A` (ej. `0.70 €`) y precio por `PUDO` (ej. `0.00 €` — *permitir valor `0.00` para modelar compensaciones donde el repartidor no cobra los PUDOs a cambio de cobrar los DOBLE_A completos*).
   * Para rol `ANDARIN`: Precio por `A_PUERTA` (ej. `0.80 €`), precio por `DOBLE_A` (ej. `0.80 €`) y precio por `PUDO` (ej. `0.00 €`).

3. **Preservación de Histórico de Tarifas (Snapshot):**
   * **Regla crítica:** Cada registro de entrega diaria (`RegistroEntregaDiaria`) y carga diaria (`CargaDiariaAdmin`) debe almacenar en sus propias columnas el **precio unitario de ingreso y el precio unitario de pago vigente en el momento de su creación/aprobación** (`tarifaIngresoAplicada`, `tarifaPagoAplicada`).
   * Si el administrador modifica una tarifa hoy (ej. sube el pago de `0.70 €` a `0.75 €`), **solo aplicará a los registros futuros** y jamás recalculará ni alterará los importes históricos generados en días o meses anteriores.

### D. Flujo Operativo Diario y Cuadre de Inventario

1. **Carga Inicial del Día (Rol `ADMIN` - Editable durante el día):**
   * Cada mañana, tras escanear los paquetes en almacén, el Administrador registra el **Parte de Salida Diario** indicando: Fecha, Empresa y la **cantidad desglosada de paquetes individuales por tipo** (`cantidadAPuerta`, `cantidadPudo`, `cantidadDobleA`).
   * **Edición continua:** El administrador puede editar y actualizar estos valores en cualquier momento durante el transcurso del día si detecta cambios o ajustes en almacén.

2. **Reporte de Entregas Diarias (Roles `CONDUCTOR` y `ANDARIN`):**
   * Al finalizar su jornada, cada repartidor accede a su formulario diario y registra cuántos paquetes individuales entregó en esa fecha, seleccionando la **Empresa** y desglosando cantidades por:
     * Cantidad de paquetes `A_PUERTA`
     * Cantidad de paquetes `PUDO`
     * Cantidad de paquetes `DOBLE_A`
     * (Opcional) Paquetes con incidencia / no entregados (no generan cobro ni pago).
   * Al guardar, el sistema captura automáticamente las tarifas vigentes de esa Empresa y del Rol del empleado (`tarifaIngresoAplicada` y `tarifaPagoAplicada`).

3. **Solicitud de Paquetes No Escaneados (Excepciones con Foto en BD):**
   * Si un repartidor encuentra un paquete que el jefe no escaneó en la mañana, envía una **Solicitud de Paquete Adicional** indicando: Fecha, Empresa, Tipo de Paquete (`A_PUERTA`, `PUDO` o `DOBLE_A`), Observación y **adjuntando obligatoriamente la foto de la etiqueta/paquete** (almacenada como `BYTEA` en PostgreSQL).
   * El `ADMIN` visualiza estas solicitudes en una bandeja de **"Pendientes de Aprobación"**, abre la imagen en un visor modal y decide **Aprobar** o **Rechazar**.
   * Si se **Aprueba**, el sistema suma automáticamente `+1` al desglose correspondiente de la carga esperada de esa empresa/día y genera el registro de entrega asociado al repartidor con la tarifa vigente congelada.

4. **Pantalla de Cuadre Diario (Rol `ADMIN`):**
   * Vista comparativa por Fecha, Empresa y Tipo de Paquete:
     * `Carga Inicial Admin (Desglosada)` + `Solicitudes Extra Aprobadas` = **`Total Esperado del Día`**.
     * vs. **`Total Reportado Entregado por Repartidores`**.
   * Indicador visual de estado: **CUADRADO (Verde)** si coincide, o **DESCUADRE (Rojo)** mostrando la diferencia exacta por tipo de paquete y total global.

### E. Acumulado Mensual por Empleado y Rentabilidad por Empresa

1. **Consulta de Acumulados Mensuales (Del día 1 al último día del mes):**
   * No se requiere flujo de estados de pago ni gestión de anticipos; basta con calcular y mostrar el **acumulado exacto generado** por cada empleado en el periodo seleccionado.
   * Selector de Mes y Año (calculando dinámicamente desde el día `1` hasta el `28`, `29`, `30` o `31` según corresponda al mes).
   * Muestra el desglose de paquetes entregados por tipo y empresa, y el **Total Acumulado (€)** calculado a partir de las tarifas históricas congeladas en cada entrega (`SUM(cantidad * tarifaPagoAplicada)`).

2. **Control de Facturación y Margen de Ganancia por Empresa:**
   * Resumen financiero por empresa en un rango de fechas o mes:
     * `Total Ingresos Facturables`: `SUM(cantidad * tarifaIngresoAplicada)` desglosado por `A_PUERTA`, `PUDO` y `DOBLE_A`.
     * `Total Coste Reparto`: `SUM(cantidad * tarifaPagoAplicada)`.
     * **`Margen Neto (€) y Rentabilidad (%)`**: `Ingresos - Costes`.
   * Permite auditar fácilmente las facturas mensuales de las empresas matrices verificando exactamente cuántos `A_PUERTA`, `PUDO` y `DOBLE_A` se entregaron.

### F. Dashboards, Rankings y Perfil Detallado del Empleado

1. **Dashboard Principal (`ADMIN`):**
   * KPIs del día y del mes en curso: Total paquetes entregados, Ingresos estimados, Coste acumulado de reparto, Margen neto (€) y Solicitudes de foto pendientes.
   * **Ranking de Repartidores (Top Productividad):** Tabla/gráfico ordenado de mayor a menor volumen de paquetes entregados en el mes, mostrando badge de rol (`CONDUCTOR`/`ANDARIN`), total paquetes por tipo y total acumulado generado (€).
   * **Ranking de Rentabilidad por Empresa:** Comparativa de volumen, ingresos, costes y margen neto por empresa.

2. **Vista de Perfil / Ficha Histórica de Empleado:**
   * Al hacer clic en cualquier empleado desde el ranking o la lista de usuarios, abrir su ficha detallada con:
     * Datos personales, documento (`DNI`/`NIE`/`PASAPORTE`), rol, `username` y botón para desencriptar y visualizar su contraseña actual (solo `ADMIN`).
     * Gráfico o tabla evolutiva de su récord de paquetes entregados mes a mes.
     * Tabla histórica de acumulados generados por mes (del día 1 a fin de mes).

## 4. Entregables Esperados de Copilot

Por favor, estructura la solución siguiendo las mejores prácticas de Spring Boot (`controller`, `service`, `repository`, `model/entity`, `dto`, `config/security`) y proporciona:

1. **Diseño de Entidades JPA** con sus relaciones (`Usuario`, `Empresa`, `TarifaEmpresa`, `CargaDiariaAdmin`, `RegistroEntregaDiaria`, `SolicitudPaqueteExtra`) y script `data.sql` inicial con un usuario `ADMIN` por defecto (con contraseña encriptada en AES) y datos de prueba.
2. **Servicios de Seguridad y Negocio** (`CryptoService` con AES-256 para encriptar/desencriptar contraseñas, `CustomPasswordEncoder` para Spring Security, `UsuarioService` con el generador de `username` y colisiones secuenciales, `CuadreService`, `RentabilidadService`, `DashboardService`).
3. **Configuración de Seguridad (`SecurityFilterChain`)** protegiendo las rutas `/admin/**` y `/reparto/**` según el rol, y controlador seguro para servir las imágenes `BYTEA` desde PostgreSQL.
4. **Controladores MVC y Vistas Thymeleaf completas** (usando un layout base con sidebar/navbar dinámico según rol) para todos los formularios, edición de carga diaria, tablas de cuadre, visor modal de fotos de solicitudes, configuración de tarifas, desencriptado de claves y dashboards.

## 5. Mejoras Futuras (Backlog - Pendiente de Validación con Cliente)

* **Excepción Tarifaria Individual por Empleado:** Actualmente las tarifas de pago están estandarizadas por `Empresa + Rol + TipoPaquete`. Como evolución futura (a validar con el cliente), se puede añadir una tabla opcional `TarifaEspecialUsuario` que permita sobrescribir la tarifa base del rol para un empleado específico (ej. pagar `+0.10 €` adicionales por paquete a un empleado con responsabilidades extra) o registrar bonos puntuales sin alterar la tarifa general del rol.

## ACUÉRDATE: configuración pendiente para la Fase 2

Antes de habilitar el cifrado AES-256, configurar el secreto `APP_CRYPTO_AES_KEY` en las variables de entorno o en el gestor de secretos del entorno. Debe contener una clave aleatoria de 32 bytes codificada en Base64 y exponerse a la aplicación mediante la propiedad `app.security.crypto.aes-key` (por ejemplo, `${APP_CRYPTO_AES_KEY}`).

No incluir el valor real en este documento, en Git ni en el chat. La clave debe mantenerse estable y respaldarse de forma segura: perderla o cambiarla sin un plan de migración impediría descifrar las contraseñas ya almacenadas.

Para obtenerla en PowerShell: `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`. Para macOS/Linux: `openssl rand -base64 32`. Añadirla como `APP_CRYPTO_AES_KEY` a `.env` local y a los secretos del despliegue (Render, Railway u otro), no a `.env.example`.