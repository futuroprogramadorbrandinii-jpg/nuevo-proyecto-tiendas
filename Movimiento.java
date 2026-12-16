import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Movimiento {
    public enum Tipo {
        VENTA,
        COMPRA
    }

    private final Tipo tipo;
    private final long productoId;
    private final String nombreProducto;
    private final Producto.Unidad unidad;
    private final BigDecimal cantidad;
    private final BigDecimal precioUnitario;
    private final LocalDateTime fecha;

    Movimiento(Tipo tipo, long productoId, String nombreProducto, Producto.Unidad unidad,
            BigDecimal cantidad, BigDecimal precioUnitario, LocalDateTime fecha) {
        if (tipo == null || productoId <= 0 || nombreProducto == null || unidad == null
                || cantidad == null || cantidad.signum() <= 0
                || precioUnitario == null || precioUnitario.signum() <= 0 || fecha == null) {
            throw new IllegalArgumentException("Los datos del movimiento no son válidos.");
        }
        this.tipo = tipo;
        this.productoId = productoId;
        this.nombreProducto = nombreProducto;
        this.unidad = unidad;
        this.cantidad = unidad.normalizar(cantidad);
        this.precioUnitario = precioUnitario;
        this.fecha = fecha;
    }

    public Tipo getTipo() { return tipo; }
    public long getProductoId() { return productoId; }
    public String getNombreProducto() { return nombreProducto; }
    public Producto.Unidad getUnidad() { return unidad; }
    public BigDecimal getCantidad() { return cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public LocalDateTime getFecha() { return fecha; }

    public BigDecimal getTotal() {
        return precioUnitario.multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
    }
}