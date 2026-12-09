import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Movimiento {
    public enum Tipo {
        VENTA,
        COMPRA
    }

    private final Tipo tipo;
    private final long productoId;
    private final String nombreProducto;
    private final int cantidad;
    private final BigDecimal precioUnitario;
    private final LocalDateTime fecha;

    Movimiento(
            Tipo tipo,
            long productoId,
            String nombreProducto,
            int cantidad,
            BigDecimal precioUnitario,
            LocalDateTime fecha) {
        if (tipo == null || productoId <= 0 || nombreProducto == null
                || cantidad <= 0 || precioUnitario == null || precioUnitario.signum() <= 0
                || fecha == null) {
            throw new IllegalArgumentException("Los datos del movimiento no son válidos.");
        }
        this.tipo = tipo;
        this.productoId = productoId;
        this.nombreProducto = nombreProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.fecha = fecha;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public long getProductoId() {
        return productoId;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public BigDecimal getTotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
