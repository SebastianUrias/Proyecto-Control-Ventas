package com.controlventas.datos;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Archivo SQLite de la aplicación: ubicación, creación del esquema (con versión) y respaldos.
 * Cada operación abre su propia conexión; para una sola persona es suficiente y evita
 * conexiones olvidadas.
 */
public final class BaseDatos {
    static final int VERSION_ESQUEMA = 3;
    private static final String PREFIJO_RESPALDO = "ventas-";
    private static final String SUFIJO_RESPALDO = ".db";
    // Nombre del respaldo: ventas-dia-mes-año.db (por ejemplo ventas-09-10-2026.db)
    private static final DateTimeFormatter FECHA_RESPALDO = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private static final List<String> ESQUEMA_V1 = List.of(
            """
            CREATE TABLE cliente (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                apellido_paterno TEXT NOT NULL,
                apellido_materno TEXT NOT NULL DEFAULT '',
                telefono TEXT NOT NULL DEFAULT '',
                UNIQUE (nombre, apellido_paterno, apellido_materno)
            )""",
            """
            CREATE TABLE venta (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fecha TEXT NOT NULL,
                cliente_id INTEGER NOT NULL REFERENCES cliente(id),
                producto TEXT NOT NULL,
                planta TEXT NOT NULL,
                precio_tonelada TEXT NOT NULL,
                cantidad TEXT NOT NULL,
                unidad TEXT NOT NULL
            )""",
            "CREATE INDEX idx_venta_cliente ON venta(cliente_id)",
            "CREATE INDEX idx_venta_fecha ON venta(fecha)",
            """
            CREATE TABLE pago (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                venta_id INTEGER NOT NULL REFERENCES venta(id) ON DELETE CASCADE,
                orden INTEGER NOT NULL,
                tipo TEXT NOT NULL,
                monto_centavos INTEGER NOT NULL CHECK (monto_centavos > 0)
            )""",
            "CREATE INDEX idx_pago_venta ON pago(venta_id)");

    private final Path archivo;

    private BaseDatos(Path archivo) {
        this.archivo = archivo.toAbsolutePath();
    }

    /**
     * Ubicación por defecto: la propiedad -Dcontrolventas.db si existe; si no,
     * %APPDATA%\ControlVentas\ventas.db en Windows, o ~/.controlventas/ventas.db en otros sistemas.
     */
    public static Path rutaPorDefecto() {
        String manual = System.getProperty("controlventas.db");
        if (manual != null && !manual.isBlank()) {
            return Path.of(manual);
        }
        String appData = System.getenv("APPDATA");
        Path base = appData != null && !appData.isBlank()
                ? Path.of(appData, "ControlVentas")
                : Path.of(System.getProperty("user.home"), ".controlventas");
        return base.resolve("ventas.db");
    }

    public static BaseDatos abrir() {
        return abrir(rutaPorDefecto());
    }

    /** Abre (y si hace falta crea) la base de datos en esa ruta. */
    public static BaseDatos abrir(Path archivo) {
        BaseDatos bd = new BaseDatos(archivo);
        try {
            Files.createDirectories(bd.archivo.getParent());
        } catch (IOException e) {
            throw new ErrorBaseDatos("No se pudo crear la carpeta " + bd.archivo.getParent(), e);
        }
        bd.migrar();
        return bd;
    }

    public Path archivo() {
        return archivo;
    }

    public Path carpetaDatos() {
        return archivo.getParent();
    }

    public Path carpetaRespaldos() {
        return archivo.getParent().resolve("respaldos");
    }

    public Connection conectar() {
        try {
            Connection con = DriverManager.getConnection("jdbc:sqlite:" + archivo);
            try (Statement st = con.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                st.execute("PRAGMA busy_timeout = 5000");
                st.execute("PRAGMA synchronous = NORMAL");
            }
            return con;
        } catch (SQLException e) {
            throw new ErrorBaseDatos("No se pudo abrir la base de datos " + archivo, e);
        }
    }

    private void migrar() {
        try (Connection con = conectar()) {
            int version;
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("PRAGMA user_version")) {
                version = rs.getInt(1);
            }
            if (version > VERSION_ESQUEMA) {
                throw new ErrorBaseDatos("La base de datos fue creada por una versión más nueva "
                        + "de la aplicación (esquema " + version + ").");
            }
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("PRAGMA journal_mode = WAL")) {
                rs.next();
            }
            if (version > 0 && version < VERSION_ESQUEMA) {
                respaldarAntesDeMigrar(con, version);
            }
            if (version == 0) {
                con.setAutoCommit(false);
                try (Statement st = con.createStatement()) {
                    for (String sql : ESQUEMA_V1) {
                        st.executeUpdate(sql);
                    }
                    st.execute("PRAGMA user_version = 1");
                    con.commit();
                    version = 1;
                } catch (SQLException e) {
                    con.rollback();
                    throw e;
                }
            }
            if (version == 1) {
                con.setAutoCommit(false);
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("ALTER TABLE venta ADD COLUMN numero_recibo TEXT NOT NULL DEFAULT ''");
                    st.execute("PRAGMA user_version = 2");
                    con.commit();
                    version = 2;
                } catch (SQLException e) {
                    con.rollback();
                    throw e;
                }
            }
            if (version == 2) {
                con.setAutoCommit(false);
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("CREATE UNIQUE INDEX IF NOT EXISTS idx_venta_numero_recibo "
                            + "ON venta(numero_recibo) WHERE numero_recibo <> ''");
                    st.execute("PRAGMA user_version = " + VERSION_ESQUEMA);
                    con.commit();
                } catch (SQLException e) {
                    con.rollback();
                    throw e;
                }
            }
        } catch (IOException | SQLException e) {
            throw new ErrorBaseDatos("No se pudo preparar la base de datos", e);
        }
    }

    private void respaldarAntesDeMigrar(Connection con, int versionActual) throws IOException, SQLException {
        Path destino = carpetaRespaldos().resolve(
                PREFIJO_RESPALDO + "pre-migracion-v" + versionActual + SUFIJO_RESPALDO);
        if (Files.exists(destino)) {
            return;
        }
        Files.createDirectories(destino.getParent());
        Path temporal = archivoTemporal(destino);
        try {
            vaciarEn(con, temporal);
            moverConReintentos(temporal, destino);
        } catch (IOException | SQLException e) {
            limpiarTemporalSilencioso(temporal, e);
            throw e;
        }
    }

    /**
     * Crea una copia consistente de la base (una por día) en la carpeta de respaldos y deja solo
     * las últimas {@code conservar}. Devuelve false si el respaldo de ese día ya existía.
     */
    public boolean respaldarDiario(LocalDate dia, int conservar) {
        Path carpeta = carpetaRespaldos();
        Path destino = carpeta.resolve(PREFIJO_RESPALDO + FECHA_RESPALDO.format(dia) + SUFIJO_RESPALDO);
        Path formatoAnterior = carpeta.resolve(PREFIJO_RESPALDO + dia + SUFIJO_RESPALDO);   // año-mes-día
        try {
            if (Files.exists(destino) || Files.exists(formatoAnterior)) {
                return false;
            }
            Files.createDirectories(carpeta);
            Path temporal = archivoTemporal(destino);
            try {
                // Se cierra la conexión antes de mover el temporal para evitar bloqueos de archivo en Windows.
                try (Connection con = conectar()) {
                    vaciarEn(con, temporal);
                }
                moverConReintentos(temporal, destino);
            } catch (IOException | SQLException e) {
                limpiarTemporalSilencioso(temporal, e);
                throw e;
            }
            podarRespaldos(carpeta, conservar);
            return true;
        } catch (IOException | SQLException e) {
            throw new ErrorBaseDatos("No se pudo crear el respaldo", e);
        }
    }

    private static Path archivoTemporal(Path destino) {
        return destino.getParent().resolve(destino.getFileName()
                + "." + ProcessHandle.current().pid() + "-" + System.nanoTime() + ".tmp");
    }

    private static void vaciarEn(Connection con, Path temporal) throws IOException, SQLException {
        Files.deleteIfExists(temporal);
        try (PreparedStatement ps = con.prepareStatement("VACUUM INTO ?")) {
            ps.setString(1, temporal.toString());
            ps.execute();
        }
    }

    static void moverConReintentos(Path origen, Path destino) throws IOException {
        long pausaMs = 50L;
        IOException ultimoError = null;
        for (int intento = 0; intento < 6; intento++) {
            if (Files.exists(destino)) {
                borrarSilencioso(origen);
                return;
            }
            try {
                try {
                    Files.move(origen, destino, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException noAtomico) {
                    Files.move(origen, destino);
                }
                return;
            } catch (IOException e) {
                ultimoError = e;
                if (intento < 5) {
                    esperar(pausaMs);
                    pausaMs *= 2;
                }
            }
        }
        if (Files.exists(destino)) {
            borrarSilencioso(origen);
            return;
        }
        // Si el antivirus aún retiene el bloqueo de escritura/renombre sobre el temporal,
        // Files.copy solo necesita permiso de lectura para completar el respaldo en destino.
        try {
            Files.copy(origen, destino);
            borrarSilencioso(origen);
        } catch (IOException copiaError) {
            if (ultimoError != null) {
                copiaError.addSuppressed(ultimoError);
            }
            throw copiaError;
        }
    }

    private static void esperar(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void borrarSilencioso(Path archivo) {
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            archivo.toFile().deleteOnExit();
        }
    }

    private static void limpiarTemporalSilencioso(Path temporal, Throwable principal) {
        try {
            Files.deleteIfExists(temporal);
        } catch (IOException limpieza) {
            principal.addSuppressed(limpieza);
            temporal.toFile().deleteOnExit();
        }
    }

    // Se ordena por la fecha que lleva el nombre, no alfabéticamente (30-09 vendría después de 02-10).
    // Los archivos cuyo nombre no es un respaldo reconocible nunca se borran.
    private static void podarRespaldos(Path carpeta, int conservar) throws IOException {
        List<Path> respaldos;
        try (Stream<Path> archivos = Files.list(carpeta)) {
            respaldos = archivos
                    .filter(p -> fechaDeRespaldo(p).isPresent())
                    .sorted(Comparator.comparing((Path p) -> fechaDeRespaldo(p).orElseThrow()).reversed()
                            .thenComparing(Comparator.reverseOrder()))
                    .toList();
        }
        for (int i = conservar; i < respaldos.size(); i++) {
            Path antiguo = respaldos.get(i);
            try {
                Files.deleteIfExists(antiguo);
            } catch (IOException e) {
                RegistroErrores.registrarError("Poda de respaldo antiguo " + antiguo.getFileName(), e);
            }
        }
    }

    private static Optional<LocalDate> fechaDeRespaldo(Path archivo) {
        String nombre = archivo.getFileName().toString();
        if (!nombre.startsWith(PREFIJO_RESPALDO) || !nombre.endsWith(SUFIJO_RESPALDO)) {
            return Optional.empty();
        }
        String fecha = nombre.substring(PREFIJO_RESPALDO.length(), nombre.length() - SUFIJO_RESPALDO.length());
        try {
            return Optional.of(LocalDate.parse(fecha, FECHA_RESPALDO));       // dia-mes-año
        } catch (DateTimeParseException noEsNuevo) {
            try {
                return Optional.of(LocalDate.parse(fecha));                   // año-mes-día (respaldos anteriores)
            } catch (DateTimeParseException noEsRespaldo) {
                return Optional.empty();
            }
        }
    }
}
