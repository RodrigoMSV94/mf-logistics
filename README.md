# MF Logistica

Aplicacion web MVC para landing publica, acceso interno de socios y panel de facturacion con generacion de PDF.

## Stack

- Java 21
- Spring Boot 3.3.5
- Spring MVC + Thymeleaf
- Spring Security
- Spring Data JPA
- Liquibase para cambios y datos iniciales versionados
- PostgreSQL (Neon compatible)
- OpenPDF

## Estructura

- `src/main/java/com/mflogistica/domain`: modelos y excepciones de negocio
- `src/main/java/com/mflogistica/application`: DTOs, puertos y servicios de casos de uso
- `src/main/java/com/mflogistica/infrastructure`: persistencia, seguridad y adaptadores externos
- `src/main/java/com/mflogistica/web`: controladores MVC y manejo global de errores
- `src/main/resources/templates`: vistas Thymeleaf (`index.html`, `login.html`, `dashboard.html`, `facturas.html`, `datos-fiscales.html`, `security-settings.html`)

## Facturación

Desde el panel se pueden crear y editar facturas, seleccionar clientes guardados y consultar el listado paginado con búsqueda por número, cliente o NIF y filtros de fecha. Cada línea puede marcarse como incluida en la base imponible o fuera de ella; por ejemplo, una penalización externa se suma al total sin modificar el IVA ni el IRPF calculados sobre la base. El listado consulta proyecciones ligeras (sin cargar las líneas de cada factura) para evitar consultas N+1. El número de factura es único y se valida tanto en la aplicación como en PostgreSQL. Los datos del emisor se modifican desde **Datos fiscales**. Cada factura conserva una copia de los datos fiscales vigentes al crearla; los PDFs de facturas nuevas reflejan la configuración nueva, mientras que editar o volver a descargar una factura anterior conserva sus datos originales. Liquibase crea el esquema inicial y los datos de configuración de una base vacía; Hibernate valida el esquema sin modificarlo (`ddl-auto: validate`). Para cualquier cambio futuro del esquema se añadirá un nuevo changeset Liquibase.

El acceso se realiza con nombre de usuario. La cuenta inicial se configura obligatoriamente con `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD` y `APP_ADMIN_FULL_NAME`; no hay credenciales administrativas predeterminadas. La contraseña inicial debe tener al menos 16 caracteres. Las contraseñas se cifran de forma reversible con AES-256-GCM usando `APP_CRYPTO_AES_KEY`, una clave aleatoria de 32 bytes codificada en Base64. Mantén esta clave estable y respaldada en un gestor de secretos: sin ella no será posible autenticar ni descifrar las contraseñas almacenadas. Las cuentas antiguas con BCrypt conservan compatibilidad de inicio de sesión; deberán cambiar/resetear la clave para poder usar las nuevas funciones de descifrado. Un administrador puede cambiar contraseñas desde **Seguridad**; la operación solicita la contraseña actual y termina la sesión al completarse.

El sistema de reparto separa los roles `ADMIN`, `CONDUCTOR` y `ANDARIN`. Desde el panel administrativo se gestionan empleados y credenciales, empresas, tarifas, cargas, solicitudes con fotografía, cuadre y acumulados. Los repartidores usan `/reparto`; las fotos se guardan en PostgreSQL como `BYTEA`. Cada entrega conserva sus tarifas unitarias y los cambios de tarifas solo afectan a registros futuros. El backlog de tarifas especiales individuales permanece fuera del alcance.

Spring Security exige autenticación y rol de administrador en el panel, mantiene CSRF habilitado y configura cabeceras anti-iframe, MIME sniffing y referrer. En producción, el perfil `prod` confía en los encabezados del proxy inverso de Render para reconocer HTTPS; usa la URL HTTPS de Render y no expongas el contenedor directamente a Internet fuera de ese proxy. Las cookies de sesión de producción son `Secure`, `HttpOnly` y `SameSite=Lax`.

El reinicio opcional de datos de ejemplo está desactivado por defecto. Si se activa con `APP_LOCAL_DATA_RESET_ENABLED=true`, solo elimina/recrea facturas cuando la URL JDBC es loopback (`localhost`, `127.0.0.1` o `::1`); nunca se aplica a una base de datos remota y conserva la cuenta administradora. El modelo de reparto se añade mediante migraciones Liquibase versionadas; Hibernate valida el esquema (`ddl-auto: validate`) y no crea ni modifica tablas.

## Variables de entorno

- `PORT` (default `8080`)
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `APP_ADMIN_USERNAME`
- `APP_ADMIN_PASSWORD`
- `APP_ADMIN_FULL_NAME`
- `APP_CRYPTO_AES_KEY` (obligatoria: Base64 de exactamente 32 bytes aleatorios; nunca versionar)
- `APP_LOCAL_DATA_RESET_ENABLED` (default `false`; solo habilitar para pruebas con base de datos local)
- `SPRING_PROFILES_ACTIVE` (`prod` en la imagen Docker)

## Ejecucion local para desarrollo

Con Docker Desktop iniciado, ejecuta desde la raiz del proyecto:

```powershell
.\run-maven-local.ps1
```

El lanzador inicia una base PostgreSQL de desarrollo aislada en `localhost:5433` y ejecuta Maven con el perfil `local`. La base usa un volumen separado del entorno de instalacion y no borra datos al reiniciar. La primera vez genera credenciales locales y una clave AES, las guarda en `.local-dev-secrets.json` (ignorado por Git) y muestra el usuario `mfadmin` y su contraseña en la consola. No reutilices estas credenciales ni esta base para producción.

Este comando evita la conexión remota aunque exista un `application-local.yml` local con otra URL: el lanzador fuerza la URL y credenciales de la base de desarrollo. Para detener PostgreSQL sin borrar sus datos:

```powershell
docker compose -f docker-compose.dev.yml stop
```

Para ejecución empaquetada de escritorio, sigue las guías de [Windows](INSTALACION-WINDOWS.md) o [macOS](INSTALACION-MAC.md).

Consulta el [manual de la aplicación local](docs/MANUAL-APLICACION-LOCAL.md) para arrancarla, apagarla y actualizarla conservando los datos.

Para crear una entrega local con base PostgreSQL persistente y actualizaciones sin borrar datos, consulta:

- [INSTALACION-WINDOWS.md](INSTALACION-WINDOWS.md)
- [INSTALACION-MAC.md](INSTALACION-MAC.md)

## Pruebas

```powershell
mvn test
```

Configura previamente las variables obligatorias de conexión y administrador. Puedes copiar `src/main/resources/application-local.example.yml` a `application-local.yml` en la raíz y activar el perfil `local`; el archivo de la raíz está ignorado por Git y queda fuera del artefacto. La plantilla solo usa referencias a variables de entorno: no guardes contraseñas en archivos versionados.

Para crear una entrega local con base PostgreSQL persistente y actualizaciones sin borrar datos, consulta:

- [INSTALACION-WINDOWS.md](INSTALACION-WINDOWS.md)
- [INSTALACION-MAC.md](INSTALACION-MAC.md)

## Pruebas

```powershell
mvn test
```

## Docker (Render)

```powershell
docker build -t mf-logistica .
docker run --rm -p 8080:8080 `
  -e SPRING_DATASOURCE_URL `
  -e SPRING_DATASOURCE_USERNAME `
  -e SPRING_DATASOURCE_PASSWORD `
  -e APP_ADMIN_USERNAME `
  -e APP_ADMIN_PASSWORD `
  -e APP_ADMIN_FULL_NAME `
  -e APP_CRYPTO_AES_KEY `
  mf-logistica
```

El Dockerfile compila y ejecuta las pruebas Maven con Java 21 y ejecuta la aplicación con Java 21 JRE bajo el perfil `prod`. Este perfil habilita cookies de sesión seguras, desactiva mensajes técnicos de error y configura el pool de conexiones. Las migraciones Liquibase se aplican al iniciar la aplicación.
