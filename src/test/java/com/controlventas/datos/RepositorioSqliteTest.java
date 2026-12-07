package com.controlventas.datos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.controlventas.model.Cliente;
import com.controlventas.model.Pago;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.TipoPago;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

class RepositorioSqliteTest {
    private Path carpeta;
    private Path archivo;

    @BeforeEach
    void crearCarpeta() throws IOException {
        carpeta = Files.createTempDirectory("controlventas-test");
        archivo = carpeta.resolve("ventas.db");
    }

    @AfterEach
    void borrarCarpeta() throws IOException {
        try (Stream<Path> rutas = Files.walk(carpeta)) {
            for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(ruta);
            }
        }
    }

    private static Venta ventaDeEjemplo(Cliente cliente) {
        return new Venta("20261005", LocalDate.of(2026, 10, 5), cliente,
                Producto.AMONIACO, Planta.CALLE_700,
                new BigDecimal("17000"), new BigDecimal("1.2"), UnidadCantidad.TN,
                List.of(new Pago(TipoPago.TERMINAL, new BigDecimal("10000.00")),
                        new Pago(TipoPago.EFECTIVO, new BigDecimal("10400.00"))));
    }

    private static int contar(BaseDatos bd, String tabla) throws SQLException {
        try (Connection con = bd.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla)) {
            return rs.getInt(1);
        }
    }

    @Test
    void guardaYRecargaClientesYVentasConPagos() {
        RepositorioSqlite repo = new RepositorioSqlite(BaseDatos.abrir(archivo));
        Cliente juan = new Cliente("Juan", "Pérez", "López", "6671234567");
        repo.guardarCliente(juan);
        Venta venta = ventaDeEjemplo(juan);
        repo.guardarVenta(venta);

        // como si se cerrara y se volviera a abrir la aplicación
        RepositorioSqlite reabierto = new RepositorioSqlite(BaseDatos.abrir(archivo));
        List<Cliente> clientes = reabierto.cargarClientes();
        List<Venta> ventas = reabierto.cargarVentas();

        assertEquals(List.of(juan), clientes);
        assertEquals("6671234567", clientes.get(0).telefono());
        assertEquals(List.of(venta), ventas);
        assertEquals("20261005", ventas.get(0).numeroRecibo());
        assertEquals(new BigDecimal("20400.00"), ventas.get(0).total());
        assertEquals(0, ventas.get(0).total().compareTo(ventas.get(0).totalPagado()));
    }

    @Test
    void guardarUnaVentaConClienteNuevoGuardaTambienAlCliente() throws SQLException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        RepositorioSqlite repo = new RepositorioSqlite(bd);
        repo.guardarVenta(ventaDeEjemplo(new Cliente("Ana", "Ruiz", "", "6670000000")));

        assertEquals(1, contar(bd, "cliente"));
        assertEquals(1, contar(bd, "venta"));
        assertEquals(2, contar(bd, "pago"));
    }

    @Test
    void guardaNombresDeClientesEnMayusculasAunqueSeCapturenEnMinusculas() {
        RepositorioSqlite repo = new RepositorioSqlite(BaseDatos.abrir(archivo));
        Cliente ana = new Cliente("ana", "ruiz", "pérez", "6670000000");

        repo.guardarCliente(ana);

        assertEquals("ANA RUIZ PÉREZ", ana.toString());
        Cliente guardado = new RepositorioSqlite(BaseDatos.abrir(archivo))
                .cargarClientes().get(0);
        assertEquals("ANA RUIZ PÉREZ", guardado.toString());
    }

    @Test
    void noPermiteDosClientesConElMismoNombre() {
        BaseDatos bd = BaseDatos.abrir(archivo);
        new RepositorioSqlite(bd).guardarCliente(new Cliente("Ana", "Ruiz", "", "6670000000"));

        RepositorioSqlite sinCargar = new RepositorioSqlite(bd);
        ErrorBaseDatos error = assertThrows(ErrorBaseDatos.class,
                () -> sinCargar.guardarCliente(new Cliente("Ana", "Ruiz", "", "6671111111")));
        assertTrue(error.getMessage().contains("cliente"));
    }

    @Test
    void siFallaAlGuardarNoQuedaNadaAMedias() throws SQLException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        try (Connection con = bd.conectar(); Statement st = con.createStatement()) {
            st.execute("DROP TABLE pago");   // fuerza un fallo después de insertar cliente y venta
        }
        RepositorioSqlite repo = new RepositorioSqlite(bd);

        ErrorBaseDatos error = assertThrows(ErrorBaseDatos.class,
                () -> repo.guardarVenta(ventaDeEjemplo(new Cliente("Ana", "Ruiz", "", "6670000000"))));

        assertTrue(error.getMessage().contains("pago"));   // falló donde se esperaba, no antes
        assertEquals(0, contar(bd, "venta"));
        assertEquals(0, contar(bd, "cliente"));
    }

    @Test
    void abrirVariasVecesNoRepiteLaCreacionNiPierdeDatos() throws SQLException {
        RepositorioSqlite repo = new RepositorioSqlite(BaseDatos.abrir(archivo));
        repo.guardarVenta(ventaDeEjemplo(new Cliente("Ana", "Ruiz", "", "6670000000")));

        BaseDatos segunda = BaseDatos.abrir(archivo);
        BaseDatos tercera = BaseDatos.abrir(archivo);

        assertEquals(1, contar(tercera, "venta"));
        try (Connection con = segunda.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            assertEquals(BaseDatos.VERSION_ESQUEMA, rs.getInt(1));
        }
    }

    @Test
    void migraLaBaseVersionUnoYConservaLasVentasExistentes() throws SQLException {
        try (Connection con = java.sql.DriverManager.getConnection("jdbc:sqlite:" + archivo);
             Statement st = con.createStatement()) {
            st.execute("""
                    CREATE TABLE venta (
                        id INTEGER PRIMARY KEY,
                        fecha TEXT NOT NULL,
                        cliente_id INTEGER NOT NULL,
                        producto TEXT NOT NULL,
                        planta TEXT NOT NULL,
                        precio_tonelada TEXT NOT NULL,
                        cantidad TEXT NOT NULL,
                        unidad TEXT NOT NULL
                    )""");
            st.execute("""
                    INSERT INTO venta
                    VALUES (1, '2026-10-05', 1, 'UREA', 'Y', '100', '1', 'TN')
                    """);
            st.execute("PRAGMA user_version = 1");
        }

        BaseDatos bd = BaseDatos.abrir(archivo);

        assertTrue(Files.exists(bd.carpetaRespaldos().resolve("ventas-pre-migracion-v1.db")));
        try (Connection con = bd.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT numero_recibo FROM venta WHERE id = 1")) {
            assertTrue(rs.next());
            assertEquals("", rs.getString(1));
        }
        try (Connection con = bd.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            assertEquals(BaseDatos.VERSION_ESQUEMA, rs.getInt(1));
        }
    }

    @Test
    void activaModoWalEnLaBaseDeDatos() throws SQLException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        try (Connection con = bd.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA journal_mode")) {
            assertTrue(rs.next());
            assertEquals("wal", rs.getString(1).toLowerCase());
        }
    }

    @Test
    void migraLaBaseVersionDosATresConRespaldoEIndiceUnico() throws SQLException {
        try (Connection con = java.sql.DriverManager.getConnection("jdbc:sqlite:" + archivo);
             Statement st = con.createStatement()) {
            st.execute("""
                    CREATE TABLE venta (
                        id INTEGER PRIMARY KEY,
                        fecha TEXT NOT NULL,
                        cliente_id INTEGER NOT NULL,
                        producto TEXT NOT NULL,
                        planta TEXT NOT NULL,
                        precio_tonelada TEXT NOT NULL,
                        cantidad TEXT NOT NULL,
                        unidad TEXT NOT NULL,
                        numero_recibo TEXT NOT NULL DEFAULT ''
                    )""");
            st.execute("PRAGMA user_version = 2");
        }

        BaseDatos bd = BaseDatos.abrir(archivo);

        assertTrue(Files.exists(bd.carpetaRespaldos().resolve("ventas-pre-migracion-v2.db")));
        try (Connection con = bd.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            assertEquals(BaseDatos.VERSION_ESQUEMA, rs.getInt(1));
        }
    }

    @Test
    void rechazaNumeroReciboDuplicadoEnBaseDeDatosPeroPermiteMultiplesVacios() {
        BaseDatos bd = BaseDatos.abrir(archivo);
        RepositorioSqlite repo = new RepositorioSqlite(bd);
        Cliente ana = new Cliente("Ana", "Ruiz", "", "6670000000");
        repo.guardarCliente(ana);

        repo.guardarVenta(new Venta("9001", LocalDate.of(2026, 10, 5), ana,
                Producto.UREA, Planta.TRINIDAD, new BigDecimal("5000"),
                new BigDecimal("1"), UnidadCantidad.TN, List.of()));
        assertThrows(ErrorBaseDatos.class, () -> repo.guardarVenta(
                new Venta("9001", LocalDate.of(2026, 10, 6), ana,
                        Producto.UREA, Planta.TRINIDAD, new BigDecimal("5000"),
                        new BigDecimal("1"), UnidadCantidad.TN, List.of())));

        repo.guardarVenta(new Venta("", LocalDate.of(2026, 10, 7), ana,
                Producto.UREA, Planta.TRINIDAD, new BigDecimal("5000"),
                new BigDecimal("1"), UnidadCantidad.TN, List.of()));
        repo.guardarVenta(new Venta("", LocalDate.of(2026, 10, 8), ana,
                Producto.UREA, Planta.TRINIDAD, new BigDecimal("5000"),
                new BigDecimal("1"), UnidadCantidad.TN, List.of()));

        assertEquals(3, repo.cargarVentas().size());
    }

    @Test
    void actualizaElTelefonoDeUnClienteGuardado() {
        RepositorioSqlite repo = new RepositorioSqlite(BaseDatos.abrir(archivo));
        Cliente juan = new Cliente("Juan", "Pérez", "López", "6671234567");
        repo.guardarCliente(juan);
        juan.setTelefono("6679999999");
        repo.guardarCliente(juan);

        List<Cliente> clientes = new RepositorioSqlite(BaseDatos.abrir(archivo)).cargarClientes();

        assertEquals(1, clientes.size());
        assertEquals("6679999999", clientes.get(0).telefono());
    }

    @Test
    void conservaDecimalesExactosDePrecioCantidadYCentavosDeLosPagos() {
        RepositorioSqlite repo = new RepositorioSqlite(BaseDatos.abrir(archivo));
        Cliente ana = new Cliente("Ana", "Ruiz", "", "6670000000");
        Venta venta = new Venta(LocalDate.of(2026, 10, 6), ana, Producto.UREA, Planta.Y,
                new BigDecimal("12345.678"), new BigDecimal("0.375"), UnidadCantidad.TN,
                List.of(new Pago(TipoPago.EFECTIVO, new BigDecimal("4629.63"))));
        repo.guardarVenta(venta);

        RepositorioSqlite reabierto = new RepositorioSqlite(BaseDatos.abrir(archivo));
        reabierto.cargarClientes();
        Venta leida = reabierto.cargarVentas().get(0);

        assertEquals(new BigDecimal("12345.678"), leida.precioTonelada());
        assertEquals(new BigDecimal("0.375"), leida.cantidad());
        assertEquals(new BigDecimal("4629.63"), leida.pagos().get(0).monto());
        assertEquals(venta, leida);
    }

    @Test
    void respaldoDiarioCreaUnaCopiaValidaYConservaSoloLasUltimas() {
        BaseDatos bd = BaseDatos.abrir(archivo);
        new RepositorioSqlite(bd).guardarVenta(ventaDeEjemplo(new Cliente("Ana", "Ruiz", "", "6670000000")));

        assertTrue(bd.respaldarDiario(LocalDate.of(2026, 10, 1), 3));
        assertFalse(bd.respaldarDiario(LocalDate.of(2026, 10, 1), 3));   // el mismo día no se repite
        for (int dia = 2; dia <= 5; dia++) {
            assertTrue(bd.respaldarDiario(LocalDate.of(2026, 10, dia), 3));
        }

        assertTrue(Files.exists(bd.carpetaRespaldos().resolve("ventas-05-10-2026.db")));
        assertFalse(Files.exists(bd.carpetaRespaldos().resolve("ventas-01-10-2026.db")));
        assertFalse(Files.exists(bd.carpetaRespaldos().resolve("ventas-02-10-2026.db")));

        // el respaldo se abre como una base normal y trae los datos
        RepositorioSqlite desdeRespaldo = new RepositorioSqlite(
                BaseDatos.abrir(bd.carpetaRespaldos().resolve("ventas-05-10-2026.db")));
        assertEquals(1, desdeRespaldo.cargarClientes().size());
        assertEquals(1, desdeRespaldo.cargarVentas().size());
    }

    @Test
    void elNombreDelRespaldoLlevaDiaMesAnioYSePodaPorFechaReal() {
        BaseDatos bd = BaseDatos.abrir(archivo);
        // alfabéticamente 30-09 iría después de 02-10: la poda debe usar la fecha real
        bd.respaldarDiario(LocalDate.of(2026, 9, 30), 2);
        bd.respaldarDiario(LocalDate.of(2026, 10, 1), 2);
        bd.respaldarDiario(LocalDate.of(2026, 10, 2), 2);

        assertTrue(Files.exists(bd.carpetaRespaldos().resolve("ventas-02-10-2026.db")));
        assertTrue(Files.exists(bd.carpetaRespaldos().resolve("ventas-01-10-2026.db")));
        assertFalse(Files.exists(bd.carpetaRespaldos().resolve("ventas-30-09-2026.db")));
    }

    @Test
    void reconoceRespaldosDelFormatoAnteriorYNoBorraArchivosAjenos() throws IOException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        Files.createDirectories(bd.carpetaRespaldos());
        Path viejo = bd.carpetaRespaldos().resolve("ventas-2026-09-01.db");      // año-mes-día
        Path viejoDeHoy = bd.carpetaRespaldos().resolve("ventas-2026-10-03.db");
        Path ajeno = bd.carpetaRespaldos().resolve("notas.txt");
        Files.writeString(viejo, "x");
        Files.writeString(viejoDeHoy, "x");
        Files.writeString(ajeno, "x");

        assertFalse(bd.respaldarDiario(LocalDate.of(2026, 10, 3), 2));   // ese día ya tenía respaldo
        assertTrue(bd.respaldarDiario(LocalDate.of(2026, 10, 4), 2));    // poda: quedan 04-10 y 03-10

        assertFalse(Files.exists(viejo));
        assertTrue(Files.exists(viejoDeHoy));
        assertTrue(Files.exists(bd.carpetaRespaldos().resolve("ventas-04-10-2026.db")));
        assertTrue(Files.exists(ajeno));
    }

    @Test
    void modificarUnClienteConservaSusVentas() throws SQLException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        RepositorioSqlite repo = new RepositorioSqlite(bd);
        Cliente juan = new Cliente("Juan", "Pérez", "López", "6671234567");
        repo.guardarVenta(ventaDeEjemplo(juan));

        repo.modificarCliente(juan, "juana", "pérez", "soto", "6679999999");

        assertEquals("JUANA PÉREZ SOTO", juan.toString());       // el objeto en memoria también cambió
        RepositorioSqlite reabierto = new RepositorioSqlite(BaseDatos.abrir(archivo));
        List<Cliente> clientes = reabierto.cargarClientes();
        List<Venta> ventas = reabierto.cargarVentas();
        assertEquals(1, clientes.size());
        assertEquals("JUANA PÉREZ SOTO", clientes.get(0).toString());
        assertEquals("6679999999", clientes.get(0).telefono());
        assertEquals(1, ventas.size());
        assertEquals("JUANA PÉREZ SOTO", ventas.get(0).cliente().toString());
        assertEquals(1, contar(bd, "cliente"));
    }

    @Test
    void noPermiteModificarAUnNombreQueYaExisteYNoCambiaNada() {
        RepositorioSqlite repo = new RepositorioSqlite(BaseDatos.abrir(archivo));
        Cliente ana = new Cliente("Ana", "Ruiz", "", "6670000000");
        Cliente juan = new Cliente("Juan", "Pérez", "López", "6671234567");
        repo.guardarCliente(ana);
        repo.guardarCliente(juan);

        ErrorBaseDatos error = assertThrows(ErrorBaseDatos.class,
                () -> repo.modificarCliente(juan, "Ana", "Ruiz", "", "6671234567"));
        assertTrue(error.getMessage().contains("modificar"));

        assertEquals("JUAN PÉREZ LÓPEZ", juan.toString());       // en memoria sigue igual
        assertEquals(2, new RepositorioSqlite(BaseDatos.abrir(archivo)).cargarClientes().size());
    }

    @Test
    void eliminaUnClienteSinVentasPeroNoUnoConVentas() {
        RepositorioSqlite repo = new RepositorioSqlite(BaseDatos.abrir(archivo));
        Cliente sinVentas = new Cliente("Ana", "Ruiz", "", "6670000000");
        Cliente conVentas = new Cliente("Juan", "Pérez", "López", "6671234567");
        repo.guardarCliente(sinVentas);
        repo.guardarVenta(ventaDeEjemplo(conVentas));

        ErrorBaseDatos error = assertThrows(ErrorBaseDatos.class, () -> repo.eliminarCliente(conVentas));
        assertTrue(error.getMessage().contains("venta"));
        repo.eliminarCliente(sinVentas);

        List<Cliente> clientes = new RepositorioSqlite(BaseDatos.abrir(archivo)).cargarClientes();
        assertEquals(List.of(conVentas), clientes);
    }

    @Test
    void eliminarUnaVentaBorraSusPagosYDejaAlCliente() throws SQLException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        new RepositorioSqlite(bd).guardarVenta(ventaDeEjemplo(new Cliente("Juan", "Pérez", "López", "6671234567")));

        // como si se reabriera la aplicación: la venta que se elimina es una de las cargadas
        RepositorioSqlite reabierto = new RepositorioSqlite(BaseDatos.abrir(archivo));
        reabierto.cargarClientes();
        Venta cargada = reabierto.cargarVentas().get(0);
        reabierto.eliminarVenta(cargada);

        assertEquals(0, contar(bd, "venta"));
        assertEquals(0, contar(bd, "pago"));
        assertEquals(1, contar(bd, "cliente"));
        ErrorBaseDatos error = assertThrows(ErrorBaseDatos.class, () -> reabierto.eliminarVenta(cargada));
        assertTrue(error.getMessage().contains("venta"));
    }

    @Test
    void eliminarUnaVentaRecienGuardadaTambienFunciona() throws SQLException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        RepositorioSqlite repo = new RepositorioSqlite(bd);
        Venta venta = ventaDeEjemplo(new Cliente("Juan", "Pérez", "López", "6671234567"));
        repo.guardarVenta(venta);

        repo.eliminarVenta(venta);

        assertEquals(0, contar(bd, "venta"));
    }

    @Test
    void respaldoDiarioNoDejaArchivosTemporales() throws IOException {
        BaseDatos bd = BaseDatos.abrir(archivo);
        new RepositorioSqlite(bd).guardarVenta(ventaDeEjemplo(new Cliente("Ana", "Ruiz", "", "6670000000")));

        assertTrue(bd.respaldarDiario(LocalDate.of(2026, 12, 6), 5));

        try (Stream<Path> archivos = Files.list(bd.carpetaRespaldos())) {
            List<Path> temporales = archivos
                    .filter(p -> p.getFileName().toString().endsWith(".tmp"))
                    .toList();
            assertEquals(List.of(), temporales);
        }
    }

    @Test
    void moverConReintentosMueveArchivoYLimpiaOrigenSiDestinoYaExiste() throws IOException {
        Path origen = carpeta.resolve("origen.tmp");
        Path destino = carpeta.resolve("destino.db");
        Files.writeString(origen, "nuevo");

        BaseDatos.moverConReintentos(origen, destino);
        assertFalse(Files.exists(origen));
        assertEquals("nuevo", Files.readString(destino));

        Path otroOrigen = carpeta.resolve("otro.tmp");
        Files.writeString(otroOrigen, "duplicado");
        BaseDatos.moverConReintentos(otroOrigen, destino);
        assertFalse(Files.exists(otroOrigen));
        assertEquals("nuevo", Files.readString(destino));
    }
}
