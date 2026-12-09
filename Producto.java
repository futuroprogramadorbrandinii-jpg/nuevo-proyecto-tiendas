import java.math.BigDecimal;

public class Producto {
    private final long id;
    private final String nombre;
    private final BigDecimal precioVenta;
    private final int umbralAviso;
    private int existencias;

    Producto(long id, String nombre, BigDecimal precioVenta, int existencias, int umbralAviso) {
        if (id <= 0 || nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El producto necesita un ID y un nombre.");
        }
        if (precioVenta == null || precioVenta.signum() <= 0) {
            throw new IllegalArgumentException("El precio de venta debe ser mayor que cero.");
        }
        if (existencias < 0 || umbralAviso < 0) {
            throw new IllegalArgumentException("Las existencias y el umbral no pueden ser negativos.");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.precioVenta = precioVenta;
        this.existencias = existencias;
        this.umbralAviso = umbralAviso;
    }

    public long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public int getExistencias() {
        return existencias;
    }

    public int getUmbralAviso() {
        return umbralAviso;
    }

    void agregarExistencias(int cantidad) {
        if (cantidad < 0 || cantidad > Integer.MAX_VALUE - existencias) {
            throw new IllegalArgumentException("Las existencias superan el límite permitido.");
        }
        existencias += cantidad;
    }

    void quitarExistencias(int cantidad) {
        if (cantidad < 0 || cantidad > existencias) {
            throw new IllegalArgumentException("No hay suficientes existencias para quitar.");
        }
        existencias -= cantidad;
    }
}
