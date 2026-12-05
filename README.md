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

## Crear instalador de Windows

El instalador incluye su propio runtime de Java: la laptop donde se instale no
necesita tener Java ni Maven. Para generarlo, la computadora de desarrollo
requiere JDK 25, Maven y WiX Toolset 3.11.2. Descarga
[`wix311-binaries.zip`](https://github.com/wixtoolset/wix3/releases/tag/wix3112rtm),
descomprímelo y pasa a `-WixBinPath` la carpeta donde quedaron `candle.exe` y
`light.exe`:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\build-exe.ps1 `
  -WixBinPath "C:\ruta\que\contiene\candle.exe"
```

El instalador se genera en `dist\ControlVentas-1.0.0.exe`. Copia ese archivo a
la laptop externa y ejecútalo; se instala solo para el usuario actual y crea
accesos directos en el menú Inicio y el escritorio. La primera ejecución crea
una base de datos vacía en `%APPDATA%\ControlVentas\ventas.db`. Para trasladar
ventas existentes, copia también ese archivo de base de datos a la misma ruta
en la laptop nueva antes de abrir la aplicación. Como el instalador no está
firmado digitalmente, Windows puede mostrar una advertencia de SmartScreen.