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
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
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
 *   <li>Cada cliente y cada venta en memoria se relaciona con su fila por IDENTIDAD del objeto
 *       (no por nombre), así un cliente puede cambiar de nombre sin perder sus ventas.</li>
 * </ul>
 * Llamar primero a {@link #cargarClientes()} y después a {@link #cargarVentas()}.
 */
public final class RepositorioSqlite {
    private final BaseDatos bd;
    private final Map<Cliente, Long> idsPorCliente = new IdentityHashMap<>();
    private final Map<Long, Cliente> clientesPorId = new HashMap<>();
    private final Map<Venta, Long> idsPorVenta = new IdentityHashMap<>();

    public RepositorioSqlite(BaseDatos bd) {
        this.bd = bd;
    }

    // ------------------------------------------------------------------ lectura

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
        idsPorVenta.clear();
        List<Venta> ventas = new ArrayList<>();
        try (Connection con = bd.conectar()) {
            Map<Long, List<Pago>> pagosPorVenta = leerPagos(con);
            String sql = "SELECT id, fecha, cliente_id, producto, planta, precio_tonelada, "
                    + "cantidad, unidad, numero_recibo FROM venta ORDER BY fecha, id";
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    long id = rs.getLong(1);
                    try {
                        Cliente cliente = clientesPorId.get(rs.getLong(3));
                        if (cliente == null) {
                            throw new ErrorBaseDatos("no se encontró su cliente");
                        }
                        Venta venta = new Venta(
                                rs.getString(9),
                                LocalDate.parse(rs.getString(2)),
                                cliente,
                                Producto.valueOf(rs.getString(4)),
                                Planta.valueOf(rs.getString(5)),
                                new BigDecimal(rs.getString(6)),
                                new BigDecimal(rs.getString(7)),
                                UnidadCantidad.valueOf(rs.getString(8)),
                                pagosPorVenta.getOrDefault(id, List.of()));
                        idsPorVenta.put(venta, id);
                        ventas.add(venta);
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

    // ------------------------------------------------------------------ clientes

    /** Crea el cliente, o si ya estaba guardado actualiza su teléfono. */
    public void guardarCliente(Cliente cliente) {
        String nombre = mayusculas(cliente.nombre());
        String apellidoPaterno = mayusculas(cliente.apellidoPaterno());
        String apellidoMaterno = mayusculas(cliente.apellidoMaterno());
        try (Connection con = bd.conectar()) {
            Long id = idDe(cliente);
            if (id != null) {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE cliente SET nombre = ?, apellido_paterno = ?, "
                                + "apellido_materno = ?, telefono = ? WHERE id = ?")) {
                    ps.setString(1, nombre);
                    ps.setString(2, apellidoPaterno);
                    ps.setString(3, apellidoMaterno);
                    ps.setString(4, cliente.telefono());
                    ps.setLong(5, id);
                    ps.executeUpdate();
                }
            } else {
                registrar(cliente, insertarCliente(con, cliente));
            }
            cliente.modificar(nombre, apellidoPaterno, apellidoMaterno, cliente.telefono());
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo guardar el cliente " + cliente, e);
        }
    }

    /**
     * Cambia nombre, apellidos y teléfono de un cliente ya guardado. Sus ventas se conservan.
     * El objeto en memoria solo se modifica si la base se actualizó bien.
     */
    public void modificarCliente(Cliente cliente, String nombre, String apellidoPaterno,
                                 String apellidoMaterno, String telefono) {
        Long id = idDe(cliente);
        if (id == null) {
            throw new ErrorBaseDatos("El cliente " + cliente + " no está guardado en la base de datos.");
        }
        String nombreMayusculas = mayusculas(nombre);
        String paternoMayusculas = mayusculas(apellidoPaterno);
        String maternoMayusculas = mayusculas(apellidoMaterno);
        String sql = "UPDATE cliente SET nombre = ?, apellido_paterno = ?, apellido_materno = ?, "
                + "telefono = ? WHERE id = ?";
        try (Connection con = bd.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nombreMayusculas);
            ps.setString(2, paternoMayusculas);
            ps.setString(3, maternoMayusculas);
            ps.setString(4, telefono.trim());
            ps.setLong(5, id);
            if (ps.executeUpdate() != 1) {
                throw new ErrorBaseDatos("El cliente " + cliente + " ya no existe en la base de datos.");
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo modificar el cliente " + cliente, e);
        }
        cliente.modificar(nombreMayusculas, paternoMayusculas, maternoMayusculas, telefono);
    }

    /** Elimina un cliente que no tenga ventas. Si tiene, hay que eliminar primero sus ventas. */
    public void eliminarCliente(Cliente cliente) {
        Long id = idDe(cliente);
        if (id == null) {
            throw new ErrorBaseDatos("El cliente " + cliente + " no está guardado en la base de datos.");
        }
        try (Connection con = bd.conectar()) {
            int ventas;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT COUNT(*) FROM venta WHERE cliente_id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    ventas = rs.getInt(1);
                }
            }
            if (ventas > 0) {
                throw new ErrorBaseDatos("No se puede eliminar a " + cliente + ": tiene " + ventas
                        + " venta(s) registradas. Elimina primero esas ventas.");
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM cliente WHERE id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo eliminar el cliente " + cliente, e);
        }
        idsPorCliente.remove(cliente);
        clientesPorId.remove(id);
    }

    // ------------------------------------------------------------------ ventas

    /** Guarda la venta con sus pagos en una sola transacción: o se guarda todo o nada. */
    public void guardarVenta(Venta venta) {
        Long idConocido = idDe(venta.cliente());
        try (Connection con = bd.conectar()) {
            con.setAutoCommit(false);
            try {
                long clienteId = idConocido != null ? idConocido : insertarCliente(con, venta.cliente());
                long ventaId = insertarVenta(con, venta, clienteId);
                insertarPagos(con, ventaId, venta.pagos());
                con.commit();
                if (idConocido == null) {
                    normalizarMayusculas(venta.cliente());
                    registrar(venta.cliente(), clienteId);   // solo después de confirmar
                }
                idsPorVenta.put(venta, ventaId);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo guardar la venta", e);
        }
    }

    /**
     * Elimina la venta y sus pagos. La venta debe ser un objeto que se guardó o cargó con este
     * repositorio (se localiza por identidad).
     */
    public void eliminarVenta(Venta venta) {
        Long id = idsPorVenta.get(venta);
        if (id == null) {
            throw new ErrorBaseDatos("Esa venta no está guardada en la base de datos.");
        }
        try (Connection con = bd.conectar();
             PreparedStatement ps = con.prepareStatement("DELETE FROM venta WHERE id = ?")) {   // sus pagos se van en cascada
            ps.setLong(1, id);
            if (ps.executeUpdate() != 1) {
                throw new ErrorBaseDatos("Esa venta ya no existe en la base de datos.");
            }
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo eliminar la venta", e);
        }
        idsPorVenta.remove(venta);
    }

    // ------------------------------------------------------------------ internos

    /** Id de la fila del cliente: primero por identidad; si no, por nombre igual. */
    private Long idDe(Cliente cliente) {
        Long id = idsPorCliente.get(cliente);
        if (id != null) {
            return id;
        }
        for (Map.Entry<Long, Cliente> entrada : clientesPorId.entrySet()) {
            if (entrada.getValue().equals(cliente)) {
                return entrada.getKey();
            }
        }
        return null;
    }

    private void registrar(Cliente cliente, long id) {
        idsPorCliente.put(cliente, id);
        clientesPorId.put(id, cliente);
    }

    private static long insertarCliente(Connection con, Cliente cliente) throws SQLException {
        String sql = "INSERT INTO cliente (nombre, apellido_paterno, apellido_materno, telefono) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, mayusculas(cliente.nombre()));
            ps.setString(2, mayusculas(cliente.apellidoPaterno()));
            ps.setString(3, mayusculas(cliente.apellidoMaterno()));
            ps.setString(4, cliente.telefono());
            ps.executeUpdate();
            return ultimoId(con);
        }
    }

    private static String mayusculas(String texto) {
        return texto.trim().toUpperCase(Locale.forLanguageTag("es-MX"));
    }

    private static void normalizarMayusculas(Cliente cliente) {
        cliente.modificar(mayusculas(cliente.nombre()), mayusculas(cliente.apellidoPaterno()),
                mayusculas(cliente.apellidoMaterno()), cliente.telefono());
    }

    private static long insertarVenta(Connection con, Venta venta, long clienteId) throws SQLException {
        String sql = "INSERT INTO venta (fecha, cliente_id, producto, planta, precio_tonelada, "
                + "cantidad, unidad, numero_recibo) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, venta.fecha().toString());
            ps.setLong(2, clienteId);
            ps.setString(3, venta.producto().name());
            ps.setString(4, venta.planta().name());
            ps.setString(5, venta.precioTonelada().toPlainString());
            ps.setString(6, venta.cantidad().toPlainString());
            ps.setString(7, venta.unidadCantidad().name());
            ps.setString(8, venta.numeroRecibo());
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
