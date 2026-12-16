import java.math.BigDecimal;
import java.math.RoundingMode;

public class Producto {
    public enum Unidad {
        PIEZA("Pieza", "pza"),
        KILOGRAMO("Kilogramo", "kg");

        private final String nombre;
        private final String abreviatura;

        Unidad(String nombre, String abreviatura) {
            this.nombre = nombre;
            this.abreviatura = abreviatura;
        }

        public String getNombre() {
            return nombre;
        }

        public String getAbreviatura() {
            return abreviatura;
        }

        /** Piezas: enteros. Kilogramos: hasta 3 decimales. */
        public BigDecimal normalizar(BigDecimal cantidad) {
            if (cantidad == null) {
                throw new IllegalArgumentException("La cantidad es obligatoria.");
            }
            if (this == PIEZA) {
                try {
                    return cantidad.setScale(0, RoundingMode.UNNECESSARY);
                } catch (ArithmeticException ex) {
                    throw new IllegalArgumentException("Las piezas deben ser un número entero.");
                }
            }
            return cantidad.setScale(3, RoundingMode.HALF_UP);
        }

        public String formato(BigDecimal cantidad) {
            String texto = cantidad.signum() == 0 ? "0" : cantidad.stripTrailingZeros().toPlainString();
            return texto + " " + abreviatura;
        }
    }

    private final long id;
    private final String nombre;
    private final Unidad unidad;
    private final BigDecimal precioVenta;
    private final BigDecimal umbralAviso;
    private BigDecimal existencias;

    Producto(long id, String nombre, Unidad unidad, BigDecimal precioVenta,
            BigDecimal existencias, BigDecimal umbralAviso) {
        if (id <= 0 || nombre == null || nombre.trim().isEmpty() || unidad == null) {
            throw new IllegalArgumentException("El producto necesita un ID, un nombre y una unidad.");
        }
        if (precioVenta == null || precioVenta.signum() <= 0) {
            throw new IllegalArgumentException("El precio de venta debe ser mayor que cero.");
        }
        if (existencias == null || umbralAviso == null
                || existencias.signum() < 0 || umbralAviso.signum() < 0) {
            throw new IllegalArgumentException("Las existencias y el aviso no pueden ser negativos.");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.unidad = unidad;
        this.precioVenta = precioVenta;
        this.existencias = unidad.normalizar(existencias);
        this.umbralAviso = unidad.normalizar(umbralAviso);
    }

    public long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Unidad getUnidad() {
        return unidad;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public BigDecimal getExistencias() {
        return existencias;
    }

    public BigDecimal getUmbralAviso() {
        return umbralAviso;
    }

    void agregarExistencias(BigDecimal cantidad) {
        BigDecimal c = unidad.normalizar(cantidad);
        if (c.signum() < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }
        existencias = existencias.add(c);
    }

    void quitarExistencias(BigDecimal cantidad) {
        BigDecimal c = unidad.normalizar(cantidad);
        if (c.signum() < 0 || c.compareTo(existencias) > 0) {
            throw new IllegalArgumentException("No hay suficientes existencias para quitar.");
        }
        existencias = existencias.subtract(c);
    }
}