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
        return new Venta(LocalDate.of(2026, 10, 5), cliente, Producto.AMONIACO, Planta.CALLE_700,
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
    void noPermiteDosClientesConElMismoNombre() {
        BaseDatos bd = BaseDatos.abrir(archivo);
        new RepositorioSqlite(bd).guardarCliente(new Cliente("Ana", "Ruiz", "", "6670000000"));

        RepositorioSqlite sinCargar = new RepositorioSqlite(bd);
        assertThrows(ErrorBaseDatos.class,
                () -> sinCargar.guardarCliente(new Cliente("Ana", "Ruiz", "", "6671111111")));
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
            assertEquals(1, rs.getInt(1));
        }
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

        assertTrue(Files.exists(bd.carpetaRespaldos().resolve("ventas-2026-10-05.db")));
        assertFalse(Files.exists(bd.carpetaRespaldos().resolve("ventas-2026-10-01.db")));
        assertFalse(Files.exists(bd.carpetaRespaldos().resolve("ventas-2026-10-02.db")));

        // el respaldo se abre como una base normal y trae los datos
        RepositorioSqlite desdeRespaldo = new RepositorioSqlite(
                BaseDatos.abrir(bd.carpetaRespaldos().resolve("ventas-2026-10-05.db")));
        assertEquals(1, desdeRespaldo.cargarClientes().size());
        assertEquals(1, desdeRespaldo.cargarVentas().size());
    }
}
