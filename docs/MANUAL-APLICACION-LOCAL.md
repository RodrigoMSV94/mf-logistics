# Manual de la aplicación local

Este manual explica cómo arrancar, apagar y actualizar MF Logística durante el desarrollo. La aplicación usa una base PostgreSQL local en Docker, independiente de cualquier base remota.

## Requisitos

- Docker Desktop instalado e iniciado.
- Java 21 y Maven instalados.
- PowerShell abierto en la carpeta raíz del proyecto.

```powershell
cd C:\Users\rodri\Documents\MF_Logistica\mf-logistics
```

## Arrancar la aplicación

Ejecuta:

```powershell
.\run-maven-local.ps1
```

El script inicia PostgreSQL en Docker si hace falta, espera a que esté disponible y arranca Spring Boot con el perfil `local`. Cuando termine de iniciar, abre <http://localhost:8080/login>.

El usuario inicial es `mfadmin`. La contraseña está en el campo `adminPassword` del archivo `.local-dev-secrets.json`, en la raíz del proyecto. Ese archivo también contiene secretos necesarios para conservar el acceso; no lo borres ni lo compartas.

Mantén abierta la terminal mientras uses la aplicación. Ahí aparecerán los mensajes de ejecución. La aplicación también guarda un registro rotativo en `logs/mf-logistica.log` (hasta 10 MB por archivo y 14 días de historial). Para consultarlo desde PowerShell:

```powershell
Get-Content .\logs\mf-logistica.log -Tail 100
```

Los errores al guardar una carga diaria incluyen el detalle técnico en ese registro; la pantalla muestra un mensaje para el administrador. La ruta se puede cambiar mediante la variable `LOGGING_FILE_NAME`.

## Apagar la aplicación

En la terminal donde está ejecutándose Maven, pulsa **Ctrl+C**. Esto detiene Spring Boot, pero deja PostgreSQL encendido.

Para detener también PostgreSQL y liberar más memoria, abre otra ventana de PowerShell en la carpeta del proyecto y ejecuta:

```powershell
docker compose -f docker-compose.dev.yml stop
```

Puedes cerrar Docker Desktop después. Los datos se mantienen en el volumen persistente `mf_logistica_dev_postgres`.

## Volver a arrancar

1. Inicia Docker Desktop y espera a que el motor esté listo.
2. Desde la raíz del proyecto, ejecuta:

   ```powershell
   .\run-maven-local.ps1
   ```

El script vuelve a iniciar PostgreSQL si estaba detenido y arranca la aplicación con los mismos datos locales.

## Actualizar después de cambiar el código

1. Detén la aplicación con **Ctrl+C** en la terminal de Maven.
2. Guarda tus cambios.
3. Vuelve a ejecutar:

   ```powershell
   .\run-maven-local.ps1
   ```

Maven compilará los cambios y arrancará la versión actualizada. No es necesario reconstruir la imagen Docker: Docker solo ejecuta PostgreSQL en este flujo.

## Persistencia y cuidado de los datos

- Los registros permanecen aunque apagues o reinicies Spring Boot, PostgreSQL o Docker Desktop.
- El volumen PostgreSQL es local y no se comparte con la base remota.
- No ejecutes `docker compose -f docker-compose.dev.yml down -v`: la opción `-v` elimina permanentemente el volumen y sus datos.
- No borres `.local-dev-secrets.json`: perder la clave AES puede impedir usar las contraseñas cifradas almacenadas localmente.
- El reinicio de datos de ejemplo está desactivado en el lanzador local.

## Solución de problemas

**Revisar errores o actividad de la aplicación:** consulta `logs/mf-logistica.log` en la carpeta del proyecto o la salida de la terminal donde se inició Maven.

**Docker no está disponible o no conecta con el motor:** abre Docker Desktop, espera a que indique que el motor está iniciado y vuelve a ejecutar el script.

**El puerto 8080 ya está en uso:** detén la otra aplicación que lo esté usando antes de arrancar MF Logística.

**No puedes iniciar sesión:** comprueba el usuario `mfadmin` y la contraseña `adminPassword` en `.local-dev-secrets.json`. No reemplaces ni elimines el archivo para resolver el problema.
