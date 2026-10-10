package com.controlventas.datos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.controlventas.model.Cliente;
import com.controlventas.model.Pago;
import com.controlventas.model.Planta;
import com.controlventas.model.Producto;
import com.controlventas.model.TipoPago;
import com.controlventas.model.UnidadCantidad;
import com.controlventas.model.Venta;

/**
 * Guarda y lee clientes y ventas en SQLite.
 * <ul>
 *   <li>Precio y cantidad se guardan como texto exacto (BigDecimal) para no perder decimales.</li>
 *   <li>Cada pago se guarda en centavos (entero).</li>
 *   <li>Producto, planta, unidad y tipo de pago se guardan por el nombre de la constante del enum
 *       (p. ej. CALLE_700), no por el texto que se muestra: así se puede cambiar la etiqueta sin
 *       romper los datos. Renombrar una constante exige migrar la base.</li>
 * </ul>
 * Llamar primero a {@link #cargarClientes()} y después a {@link #cargarVentas()}.
 */
public final class RepositorioSqlite {
    private final BaseDatos bd;
    private final Map<Cliente, Long> idsPorCliente = new HashMap<>();
    private final Map<Long, Cliente> clientesPorId = new HashMap<>();

    public RepositorioSqlite(BaseDatos bd) {
        this.bd = bd;
    }

    public List<Cliente> cargarClientes() {
        idsPorCliente.clear();
        clientesPorId.clear();
        List<Cliente> clientes = new ArrayList<>();
        String sql = "SELECT id, nombre, apellido_paterno, apellido_materno, telefono "
                + "FROM cliente ORDER BY id";
        try (Connection con = bd.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                long id = rs.getLong(1);
                Cliente cliente = new Cliente(rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getString(5));
                registrar(cliente, id);
                clientes.add(cliente);
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudieron leer los clientes", e);
        }
        return clientes;
    }

    public List<Venta> cargarVentas() {
        List<Venta> ventas = new ArrayList<>();
        try (Connection con = bd.conectar()) {
            Map<Long, List<Pago>> pagosPorVenta = leerPagos(con);
            String sql = "SELECT id, fecha, cliente_id, producto, planta, precio_tonelada, "
                    + "cantidad, unidad FROM venta ORDER BY fecha, id";
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    long id = rs.getLong(1);
                    try {
                        Cliente cliente = clientesPorId.get(rs.getLong(3));
                        if (cliente == null) {
                            throw new ErrorBaseDatos("no se encontró su cliente");
                        }
                        ventas.add(new Venta(
                                LocalDate.parse(rs.getString(2)),
                                cliente,
                                Producto.valueOf(rs.getString(4)),
                                Planta.valueOf(rs.getString(5)),
                                new BigDecimal(rs.getString(6)),
                                new BigDecimal(rs.getString(7)),
                                UnidadCantidad.valueOf(rs.getString(8)),
                                pagosPorVenta.getOrDefault(id, List.of())));
                    } catch (RuntimeException e) {
                        throw new ErrorBaseDatos("La venta " + id + " tiene datos inválidos", e);
                    }
                }
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudieron leer las ventas", e);
        }
        return ventas;
    }

    /** Crea el cliente, o si ya estaba guardado actualiza su teléfono. */
    public void guardarCliente(Cliente cliente) {
        try (Connection con = bd.conectar()) {
            Long id = idsPorCliente.get(cliente);
            if (id != null) {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE cliente SET telefono = ? WHERE id = ?")) {
                    ps.setString(1, cliente.telefono());
                    ps.setLong(2, id);
                    ps.executeUpdate();
                }
            } else {
                registrar(cliente, insertarCliente(con, cliente));
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo guardar el cliente " + cliente, e);
        }
    }

    /** Guarda la venta con sus pagos en una sola transacción: o se guarda todo o nada. */
    public void guardarVenta(Venta venta) {
        Long idConocido = idsPorCliente.get(venta.cliente());
        try (Connection con = bd.conectar()) {
            con.setAutoCommit(false);
            try {
                long clienteId = idConocido != null ? idConocido : insertarCliente(con, venta.cliente());
                long ventaId = insertarVenta(con, venta, clienteId);
                insertarPagos(con, ventaId, venta.pagos());
                con.commit();
                if (idConocido == null) {
                    registrar(venta.cliente(), clienteId);   // solo después de confirmar
                }
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo guardar la venta", e);
        }
    }

    private void registrar(Cliente cliente, long id) {
        idsPorCliente.put(cliente, id);
        clientesPorId.put(id, cliente);
    }

    private static long insertarCliente(Connection con, Cliente cliente) throws SQLException {
        String sql = "INSERT INTO cliente (nombre, apellido_paterno, apellido_materno, telefono) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cliente.nombre());
            ps.setString(2, cliente.apellidoPaterno());
            ps.setString(3, cliente.apellidoMaterno());
            ps.setString(4, cliente.telefono());
            ps.executeUpdate();
            return ultimoId(con);
        }
    }

    private static long insertarVenta(Connection con, Venta venta, long clienteId) throws SQLException {
        String sql = "INSERT INTO venta (fecha, cliente_id, producto, planta, precio_tonelada, "
                + "cantidad, unidad) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, venta.fecha().toString());
            ps.setLong(2, clienteId);
            ps.setString(3, venta.producto().name());
            ps.setString(4, venta.planta().name());
            ps.setString(5, venta.precioTonelada().toPlainString());
            ps.setString(6, venta.cantidad().toPlainString());
            ps.setString(7, venta.unidadCantidad().name());
            ps.executeUpdate();
            return ultimoId(con);
        }
    }

    private static void insertarPagos(Connection con, long ventaId, List<Pago> pagos) throws SQLException {
        String sql = "INSERT INTO pago (venta_id, orden, tipo, monto_centavos) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int orden = 0;
            for (Pago pago : pagos) {
                ps.setLong(1, ventaId);
                ps.setInt(2, orden++);
                ps.setString(3, pago.tipo().name());
                ps.setLong(4, pago.monto().movePointRight(2).longValueExact());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static Map<Long, List<Pago>> leerPagos(Connection con) throws SQLException {
        Map<Long, List<Pago>> pagos = new HashMap<>();
        String sql = "SELECT venta_id, tipo, monto_centavos FROM pago ORDER BY venta_id, orden";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                pagos.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>())
                        .add(new Pago(TipoPago.valueOf(rs.getString(2)),
                                BigDecimal.valueOf(rs.getLong(3), 2)));
            }
        }
        return pagos;
    }

    // Id del registro recién insertado en ESTA conexión (portable entre versiones del driver).
    private static long ultimoId(Connection con) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            return rs.getLong(1);
        }
    }
}
