# Proyecto-Control-Ventas

Aplicación de escritorio Java Swing para registrar ventas y generar reportes.
Las ventas se guardan en una base de datos SQLite local y se conservan al cerrar
la aplicación. En Windows, la base de datos está en
`%APPDATA%\ControlVentas\ventas.db`; los respaldos diarios se guardan en la
subcarpeta `respaldos`.

La pestaña **Reportes** permite consultar los últimos 15 o 30 días, el año actual
o todas las ventas, filtrar por planta, producto o cliente, y exportar el detalle
con totales vendido y de toneladas a PDF.

## Ejecutar desde el código fuente

Requiere JDK 25 y Maven:

```powershell
mvn compile exec:java
```

Para ejecutar las pruebas desde el código fuente:

```powershell
mvn test
```

## Crear y actualizar el instalador de Windows

El instalador incluye un runtime mínimo de Java generado con `jdeps` + `jlink`:
la laptop donde se instale no necesita tener Java ni Maven. Para generarlo, la
computadora de desarrollo requiere JDK 25, Maven y WiX Toolset 3.11.2. Descarga
[`wix311-binaries.zip`](https://github.com/wixtoolset/wix3/releases/tag/wix3112rtm),
descomprímelo y pasa a `-WixBinPath` la carpeta donde quedaron `candle.exe` y
`light.exe`:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\build-exe.ps1 `
  -WixBinPath "C:\ruta\que\contiene\candle.exe"
```

Cada compilación genera un instalador en `dist\ControlVentas-<versión>.exe` con
una versión incremental automática (también puedes indicar `-AppVersion 1.0.1`
u omitir pruebas con `-SkipTests`) y conserva el mismo `UpgradeCode` que la
versión inicial `1.0.0`.

También puedes generarlo automáticamente en la nube y publicarlo en **GitHub Releases**
mediante el flujo **`testing` → Pull Request (con tests en verde) → `main`**: al
integrar cambios de código en `main`, `.github/workflows/release.yml` incrementa la
última versión (`v1.1.0` → `1.1.1`) y publica el `.exe` automáticamente. También
soporta disparo manual desde **Actions → Release Windows Installer → Run workflow**
o mediante un tag `v*`.

### Instalar o actualizar en la laptop

- **Primera instalación**: copia el `.exe` a la laptop y ejecútalo. Se instala
  solo para el usuario actual en `%LOCALAPPDATA%\ControlVentas`, crea accesos
  directos en el menú Inicio y el escritorio, y al abrirla por primera vez crea
  la base de datos en `%APPDATA%\ControlVentas\ventas.db`.
- **Actualizar una instalación existente**: cierra ControlVentas si está
  abierta, copia el nuevo `.exe` a la laptop y ejecútalo. El instalador
  reemplaza automáticamente la versión anterior con el código nuevo y **conserva
  intactos** la base de datos `%APPDATA%\ControlVentas\ventas.db` y sus
  respaldos en `%APPDATA%\ControlVentas\respaldos` (si una actualización cambia
  el esquema de la base, además crea un respaldo previo automático antes de
  migrar).
- Para trasladar ventas existentes a otra laptop, copia `ventas.db` a
  `%APPDATA%\ControlVentas\ventas.db` antes de abrir la aplicación. Como el
  instalador no está firmado digitalmente, Windows puede mostrar una
  advertencia de SmartScreen.