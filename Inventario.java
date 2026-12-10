import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Inventario {
    private static final int MARCA_ARCHIVO = 0x544E4441;
    private static final int VERSION_ARCHIVO = 1;
    private static final int MAX_PRODUCTOS = 100000;
    private static final int MAX_MOVIMIENTOS = 1000000;

    private final Path archivo;
    private final Map<Long, Producto> productos = new LinkedHashMap<>();
    private final List<Movimiento> movimientos = new ArrayList<>();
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

    public Producto agregarProducto(String nombre, BigDecimal precioVenta, int umbralAviso)
            throws IOException {
        return agregarProducto(nombre, precioVenta, umbralAviso, 0);
    }

    public Producto agregarProducto(
            String nombre, BigDecimal precioVenta, int umbralAviso, int existenciasIniciales)
            throws IOException {
        Producto producto = new Producto(
                siguienteId, nombre, normalizarDinero(precioVenta), existenciasIniciales, umbralAviso);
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

    public void editarProducto(long productoId, String nombre, BigDecimal precioVenta,
            int umbralAviso, int existencias) throws IOException {
        Producto anterior = obtenerProducto(productoId);
        Producto editado = new Producto(
                productoId, nombre, normalizarDinero(precioVenta), existencias, umbralAviso);
        productos.put(productoId, editado);
        try {
            guardar();
        } catch (IOException ex) {
            productos.put(productoId, anterior);
            throw ex;
        }
    }

    public void registrarVenta(long productoId, int cantidad) throws IOException {
        Producto producto = obtenerProducto(productoId);
        validarCantidad(cantidad);
        if (cantidad > producto.getExistencias()) {
            throw new IllegalArgumentException(
                    "No hay existencias suficientes. Disponibles: " + producto.getExistencias() + ".");
        }
        Movimiento movimiento = new Movimiento(
                Movimiento.Tipo.VENTA,
                producto.getId(),
                producto.getNombre(),
                cantidad,
                producto.getPrecioVenta(),
                LocalDateTime.now());
        producto.quitarExistencias(cantidad);
        movimientos.add(0, movimiento);
        try {
            guardar();
        } catch (IOException ex) {
            movimientos.remove(0);
            producto.agregarExistencias(cantidad);
            throw ex;
        }
    }

    public void registrarCompra(long productoId, int cantidad, BigDecimal costoUnitario)
            throws IOException {
        Producto producto = obtenerProducto(productoId);
        validarCantidad(cantidad);
        BigDecimal costo = normalizarDinero(costoUnitario);
        Movimiento movimiento = new Movimiento(
                Movimiento.Tipo.COMPRA,
                producto.getId(),
                producto.getNombre(),
                cantidad,
                costo,
                LocalDateTime.now());
        producto.agregarExistencias(cantidad);
        movimientos.add(0, movimiento);
        try {
            guardar();
        } catch (IOException ex) {
            movimientos.remove(0);
            producto.quitarExistencias(cantidad);
            throw ex;
        }
    }

    public BigDecimal totalDelDia(Movimiento.Tipo tipo, LocalDate fecha) {
        if (tipo == null || fecha == null) {
            throw new IllegalArgumentException("El tipo y la fecha son obligatorios.");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Movimiento movimiento : movimientos) {
            if (movimiento.getTipo() == tipo
                    && movimiento.getFecha().toLocalDate().equals(fecha)) {
                total = total.add(movimiento.getTotal());
            }
        }
        return total;
    }

    private Producto obtenerProducto(long productoId) {
        Producto producto = productos.get(productoId);
        if (producto == null) {
            throw new IllegalArgumentException("El producto seleccionado ya no existe.");
        }
        return producto;
    }

    private void validarCantidad(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser un entero mayor que cero.");
        }
    }

    private BigDecimal normalizarDinero(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que cero.");
        }
        return valor.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private void cargar() throws IOException {
        if (!Files.exists(archivo)) {
            return;
        }
        try (DataInputStream entrada = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(archivo)))) {
            if (entrada.readInt() != MARCA_ARCHIVO || entrada.readInt() != VERSION_ARCHIVO) {
                throw new IOException("El archivo de inventario no tiene un formato compatible.");
            }
            int cantidadProductos = leerConteo(entrada, MAX_PRODUCTOS, "productos");
            long maximoId = 0;
            for (int i = 0; i < cantidadProductos; i++) {
                long id = entrada.readLong();
                String nombre = entrada.readUTF();
                BigDecimal precio = new BigDecimal(entrada.readUTF());
                int existencias = entrada.readInt();
                int umbral = entrada.readInt();
                Producto producto = new Producto(id, nombre, precio, existencias, umbral);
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
                int cantidad = entrada.readInt();
                BigDecimal precio = new BigDecimal(entrada.readUTF());
                LocalDateTime fecha = LocalDateTime.parse(entrada.readUTF());
                movimientos.add(new Movimiento(
                        tipo, idProducto, nombre, cantidad, precio, fecha));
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
            for (Producto producto : productos.values()) {
                salida.writeLong(producto.getId());
                salida.writeUTF(producto.getNombre());
                salida.writeUTF(producto.getPrecioVenta().toPlainString());
                salida.writeInt(producto.getExistencias());
                salida.writeInt(producto.getUmbralAviso());
            }
            salida.writeInt(movimientos.size());
            for (Movimiento movimiento : movimientos) {
                salida.writeByte(movimiento.getTipo().ordinal());
                salida.writeLong(movimiento.getProductoId());
                salida.writeUTF(movimiento.getNombreProducto());
                salida.writeInt(movimiento.getCantidad());
                salida.writeUTF(movimiento.getPrecioUnitario().toPlainString());
                salida.writeUTF(movimiento.getFecha().toString());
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