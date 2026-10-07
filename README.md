# Proyecto-Control-Ventas

Aplicación de escritorio Java Swing para registrar ventas y generar reportes.
Los datos se conservan en memoria mientras la aplicación está abierta.

La pestaña **Reportes** permite consultar los últimos 15 o 30 días, el año actual
o todas las ventas, filtrar por planta, producto o cliente, y exportar el detalle
con totales vendido y pagado a PDF.

## Ejecutar

Requiere JDK 25 o posterior y Maven:

```sh
mvn clean compile exec:java
```

Para ejecutar las pruebas:

```sh
mvn test
```