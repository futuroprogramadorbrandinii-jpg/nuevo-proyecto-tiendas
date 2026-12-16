import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Inventario {
    private static final int MARCA_ARCHIVO = 0x544E4441;
    private static final int VERSION_ARCHIVO = 2; // la versión 1 (sin unidades ni cierres) se sigue leyendo
    private static final int MAX_PRODUCTOS = 100000;
    private static final int MAX_MOVIMIENTOS = 1000000;
    private static final int MAX_CIERRES = 100000;

    private final Path archivo;
    private final Map<Long, Producto> productos = new LinkedHashMap<>();
    private final List<Movimiento> movimientos = new ArrayList<>(); // más reciente primero
    private final List<CierreCaja> cierres = new ArrayList<>();     // más reciente primero
    private long siguienteId = 1;

    public Inventario() throws IOException {
        this(Paths.get(System.getProperty("user.home"), ".tienda-local", "inventario.dat"));
    }

    public Inventario(Path archivo) throws IOException {
        if (archivo == null) {
            throw new IllegalArgumentException("La ruta de almacenamiento es obligatoria.");
        }
        this.archivo = archivo;
        cargar();
    }

    public List<Producto> getProductos() {
        return Collections.unmodifiableList(new ArrayList<>(productos.values()));
    }

    public List<Movimiento> getMovimientos() {
        return Collections.unmodifiableList(new ArrayList<>(movimientos));
    }

    public List<CierreCaja> getCierres() {
        return Collections.unmodifiableList(new ArrayList<>(cierres));
    }

    // ---------- productos ----------

    public Producto agregarProducto(String nombre, Producto.Unidad unidad, BigDecimal precioVenta,
            BigDecimal existencias, BigDecimal umbralAviso) throws IOException {
        Producto producto = new Producto(
                siguienteId, nombre, unidad, normalizarDinero(precioVenta), existencias, umbralAviso);
        siguienteId++;
        productos.put(producto.getId(), producto);
        try {
            guardar();
        } catch (IOException ex) {
            productos.remove(producto.getId());
            siguienteId--;
            throw ex;
        }
        return producto;
    }

    public void editarProducto(long productoId, String nombre, Producto.Unidad unidad,
            BigDecimal precioVenta, BigDecimal existencias, BigDecimal umbralAviso)
            throws IOException {
        Producto anterior = obtenerProducto(productoId);
        productos.put(productoId, new Producto(
                productoId, nombre, unidad, normalizarDinero(precioVenta), existencias, umbralAviso));
        try {
            guardar();
        } catch (IOException ex) {
            productos.put(productoId, anterior);
            throw ex;
        }
    }

    public void eliminarProducto(long productoId) throws IOException {
        Producto anterior = obtenerProducto(productoId);
        productos.remove(productoId);
        try {
            guardar();
        } catch (IOException ex) {
            productos.put(productoId, anterior);
            throw ex;
        }
    }

    // ---------- ventas ----------

    public void registrarVenta(long productoId, BigDecimal cantidad) throws IOException {
        Producto producto = obtenerProducto(productoId);
        BigDecimal c = producto.getUnidad().normalizar(cantidad);
        if (c.signum() <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        if (c.compareTo(producto.getExistencias()) > 0) {
            throw new IllegalArgumentException("No hay existencias suficientes. Disponibles: "
                    + producto.getUnidad().formato(producto.getExistencias()) + ".");
        }
        Movimiento movimiento = new Movimiento(Movimiento.Tipo.VENTA, producto.getId(),
                producto.getNombre(), producto.getUnidad(), c, producto.getPrecioVenta(),
                LocalDateTime.now());
        producto.quitarExistencias(c);
        movimientos.add(0, movimiento);
        try {
            guardar();
        } catch (IOException ex) {
            movimientos.remove(0);
            producto.agregarExistencias(c);
            throw ex;
        }
    }

    public static BigDecimal total(List<Movimiento> lista) {
        BigDecimal total = BigDecimal.ZERO;
        for (Movimiento m : lista) {
            total = total.add(m.getTotal());
        }
        return total;
    }

    /** Ventas con fecha posterior a "desde" y hasta "hasta" (inclusive), más recientes primero. */
    public List<Movimiento> ventasEntre(LocalDateTime desde, LocalDateTime hasta) {
        List<Movimiento> resultado = new ArrayList<>();
        for (Movimiento m : movimientos) {
            if (m.getTipo() == Movimiento.Tipo.VENTA
                    && m.getFecha().isAfter(desde) && !m.getFecha().isAfter(hasta)) {
                resultado.add(m);
            }
        }
        return resultado;
    }

    // ---------- cierres de caja ----------

    private LocalDateTime ultimoCorte() {
        return cierres.isEmpty() ? LocalDateTime.MIN : cierres.get(0).getFecha();
    }

    /** Ventas hechas desde el último cierre de caja. */
    public List<Movimiento> ventasAbiertas() {
        return ventasEntre(ultimoCorte(), LocalDateTime.MAX);
    }

    public List<Movimiento> ventasDeCierre(CierreCaja cierre) {
        int i = cierres.indexOf(cierre);
        LocalDateTime desde = (i < 0 || i + 1 >= cierres.size())
                ? LocalDateTime.MIN : cierres.get(i + 1).getFecha();
        return ventasEntre(desde, cierre.getFecha());
    }

    public CierreCaja cerrarCaja(BigDecimal cuentaExtra) throws IOException {
        BigDecimal total = total(ventasAbiertas());
        if (total.signum() == 0) {
            throw new IllegalArgumentException("No hay ventas para cerrar la caja.");
        }
        BigDecimal extra = cuentaExtra == null
                ? BigDecimal.ZERO : cuentaExtra.setScale(2, RoundingMode.HALF_UP);
        if (extra.signum() < 0 || extra.compareTo(total) > 0) {
            throw new IllegalArgumentException(
                    "La cuenta extra no puede ser negativa ni mayor que lo vendido.");
        }
        CierreCaja cierre = new CierreCaja(LocalDateTime.now(), total, extra);
        cierres.add(0, cierre);
        try {
            guardar();
        } catch (IOException ex) {
            cierres.remove(0);
            throw ex;
        }
        return cierre;
    }

    // ---------- validaciones ----------

    private Producto obtenerProducto(long productoId) {
        Producto producto = productos.get(productoId);
        if (producto == null) {
            throw new IllegalArgumentException("El producto seleccionado ya no existe.");
        }
        return producto;
    }

    private BigDecimal normalizarDinero(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que cero.");
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    // ---------- almacenamiento ----------

    private Producto.Unidad leerUnidad(DataInputStream entrada) throws IOException {
        int indice = entrada.readUnsignedByte();
        if (indice >= Producto.Unidad.values().length) {
            throw new IOException("El archivo contiene una unidad desconocida.");
        }
        return Producto.Unidad.values()[indice];
    }

    private void cargar() throws IOException {
        if (!Files.exists(archivo)) {
            return;
        }
        try (DataInputStream entrada = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(archivo)))) {
            if (entrada.readInt() != MARCA_ARCHIVO) {
                throw new IOException("El archivo de inventario no tiene un formato compatible.");
            }
            int version = entrada.readInt();
            if (version != 1 && version != 2) {
                throw new IOException("El archivo de inventario no tiene un formato compatible.");
            }
            int cantidadProductos = leerConteo(entrada, MAX_PRODUCTOS, "productos");
            long maximoId = 0;
            for (int i = 0; i < cantidadProductos; i++) {
                long id = entrada.readLong();
                String nombre = entrada.readUTF();
                Producto.Unidad unidad = version >= 2 ? leerUnidad(entrada) : Producto.Unidad.PIEZA;
                BigDecimal precio = new BigDecimal(entrada.readUTF());
                BigDecimal existencias;
                BigDecimal umbral;
                if (version >= 2) {
                    existencias = new BigDecimal(entrada.readUTF());
                    umbral = new BigDecimal(entrada.readUTF());
                } else {
                    existencias = BigDecimal.valueOf(entrada.readInt());
                    umbral = BigDecimal.valueOf(entrada.readInt());
                }
                Producto producto = new Producto(id, nombre, unidad, precio, existencias, umbral);
                if (productos.put(id, producto) != null) {
                    throw new IOException("El archivo contiene IDs de producto repetidos.");
                }
                maximoId = Math.max(maximoId, id);
            }
            siguienteId = maximoId + 1;

            int cantidadMovimientos = leerConteo(entrada, MAX_MOVIMIENTOS, "movimientos");
            for (int i = 0; i < cantidadMovimientos; i++) {
                int tipoGuardado = entrada.readUnsignedByte();
                if (tipoGuardado >= Movimiento.Tipo.values().length) {
                    throw new IOException("El archivo contiene un tipo de movimiento desconocido.");
                }
                Movimiento.Tipo tipo = Movimiento.Tipo.values()[tipoGuardado];
                long idProducto = entrada.readLong();
                String nombre = entrada.readUTF();
                Producto.Unidad unidad = version >= 2 ? leerUnidad(entrada) : Producto.Unidad.PIEZA;
                BigDecimal cantidad = version >= 2
                        ? new BigDecimal(entrada.readUTF()) : BigDecimal.valueOf(entrada.readInt());
                BigDecimal precio = new BigDecimal(entrada.readUTF());
                LocalDateTime fecha = LocalDateTime.parse(entrada.readUTF());
                movimientos.add(new Movimiento(
                        tipo, idProducto, nombre, unidad, cantidad, precio, fecha));
            }
            if (version >= 2) {
                int cantidadCierres = leerConteo(entrada, MAX_CIERRES, "cierres de caja");
                for (int i = 0; i < cantidadCierres; i++) {
                    LocalDateTime fecha = LocalDateTime.parse(entrada.readUTF());
                    BigDecimal total = new BigDecimal(entrada.readUTF());
                    BigDecimal extra = new BigDecimal(entrada.readUTF());
                    cierres.add(new CierreCaja(fecha, total, extra));
                }
            }
            if (entrada.read() != -1) {
                throw new IOException("El archivo de inventario contiene datos inesperados.");
            }
        } catch (IllegalArgumentException | java.time.DateTimeException ex) {
            throw new IOException("El archivo de inventario contiene datos inválidos.", ex);
        }
    }

    private int leerConteo(DataInputStream entrada, int maximo, String tipo) throws IOException {
        int cantidad = entrada.readInt();
        if (cantidad < 0 || cantidad > maximo) {
            throw new IOException("La cantidad de " + tipo + " guardados no es válida.");
        }
        return cantidad;
    }

    private void guardar() throws IOException {
        Path rutaAbsoluta = archivo.toAbsolutePath();
        Path directorio = rutaAbsoluta.getParent();
        if (directorio != null) {
            Files.createDirectories(directorio);
        }
        Path temporal = rutaAbsoluta.resolveSibling(rutaAbsoluta.getFileName() + ".tmp");
        try (DataOutputStream salida = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(temporal)))) {
            salida.writeInt(MARCA_ARCHIVO);
            salida.writeInt(VERSION_ARCHIVO);
            salida.writeInt(productos.size());
            for (Producto p : productos.values()) {
                salida.writeLong(p.getId());
                salida.writeUTF(p.getNombre());
                salida.writeByte(p.getUnidad().ordinal());
                salida.writeUTF(p.getPrecioVenta().toPlainString());
                salida.writeUTF(p.getExistencias().toPlainString());
                salida.writeUTF(p.getUmbralAviso().toPlainString());
            }
            salida.writeInt(movimientos.size());
            for (Movimiento m : movimientos) {
                salida.writeByte(m.getTipo().ordinal());
                salida.writeLong(m.getProductoId());
                salida.writeUTF(m.getNombreProducto());
                salida.writeByte(m.getUnidad().ordinal());
                salida.writeUTF(m.getCantidad().toPlainString());
                salida.writeUTF(m.getPrecioUnitario().toPlainString());
                salida.writeUTF(m.getFecha().toString());
            }
            salida.writeInt(cierres.size());
            for (CierreCaja c : cierres) {
                salida.writeUTF(c.getFecha().toString());
                salida.writeUTF(c.getTotalVentas().toPlainString());
                salida.writeUTF(c.getCuentaExtra().toPlainString());
            }
        }
        try {
            Files.move(temporal, rutaAbsoluta,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temporal, rutaAbsoluta, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}