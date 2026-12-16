import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CierreCaja {
    private final LocalDateTime fecha;
    private final BigDecimal totalVentas;
    private final BigDecimal cuentaExtra;

    CierreCaja(LocalDateTime fecha, BigDecimal totalVentas, BigDecimal cuentaExtra) {
        if (fecha == null || totalVentas == null || cuentaExtra == null
                || totalVentas.signum() < 0 || cuentaExtra.signum() < 0
                || cuentaExtra.compareTo(totalVentas) > 0) {
            throw new IllegalArgumentException("Los datos del cierre de caja no son válidos.");
        }
        this.fecha = fecha;
        this.totalVentas = totalVentas;
        this.cuentaExtra = cuentaExtra;
    }

    public LocalDateTime getFecha() { return fecha; }
    public BigDecimal getTotalVentas() { return totalVentas; }
    public BigDecimal getCuentaExtra() { return cuentaExtra; }
    public BigDecimal getNeto() { return totalVentas.subtract(cuentaExtra); }
} 
