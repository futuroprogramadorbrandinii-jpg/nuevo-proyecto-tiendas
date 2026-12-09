import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class interfazgrafica extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final Color COLOR_PRINCIPAL = new Color(32, 54, 79);
    private static final Color COLOR_FONDO = new Color(245, 247, 250);
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Inventario inventario;
    private final NumberFormat formatoMoneda =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
    private final DefaultTableModel modeloProductos = new DefaultTableModel(
            new Object[] {"ID", "Producto", "Precio de venta", "Existencias", "Avisar con"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel modeloMovimientos = new DefaultTableModel(
            new Object[] {"Fecha", "Movimiento", "Producto", "Cantidad", "Precio unitario", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tablaProductos = new JTable(modeloProductos);
    private final JTable tablaMovimientos = new JTable(modeloMovimientos);
    private final JLabel etiquetaVentas = new JLabel();
    private final JLabel etiquetaCompras = new JLabel();
    private final JLabel etiquetaDiferencia = new JLabel();
    private final JLabel etiquetaAvisos = new JLabel();

    public interfazgrafica() throws java.io.IOException {
        super("Punto de venta e inventario");
        inventario = new Inventario();
        construirInterfaz();
        actualizarVista();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new interfazgrafica().setVisible(true);
            } catch (java.io.IOException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "No se pudieron cargar o guardar los datos locales:\n" + ex.getMessage(),
                        "Error de almacenamiento",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void construirInterfaz() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1100, 720);
        setLocationRelativeTo(null);

        JPanel raiz = new JPanel(new BorderLayout(12, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));
        raiz.setBackground(COLOR_FONDO);
        setContentPane(raiz);

        JPanel cabecera = new JPanel(new BorderLayout(0, 10));
        cabecera.setOpaque(false);
        JLabel titulo = new JLabel("Ventas e inventario");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 24));
        titulo.setForeground(COLOR_PRINCIPAL);
        cabecera.add(titulo, BorderLayout.NORTH);

        JPanel resumen = new JPanel(new GridLayout(1, 3, 10, 0));
        resumen.setOpaque(false);
        resumen.add(crearTarjeta("Ventas de hoy", etiquetaVentas));
        resumen.add(crearTarjeta("Compras de hoy", etiquetaCompras));
        resumen.add(crearTarjeta("Ventas - compras", etiquetaDiferencia));
        cabecera.add(resumen, BorderLayout.CENTER);

        JPanel acciones = new JPanel();
        acciones.setOpaque(false);
        JButton botonProducto = crearBoton("Agregar producto");
        JButton botonVenta = crearBoton("Registrar venta");
        JButton botonCompra = crearBoton("Registrar compra");
        botonProducto.addActionListener(this::agregarProducto);
        botonVenta.addActionListener(this::registrarVenta);
        botonCompra.addActionListener(this::registrarCompra);
        acciones.add(botonProducto);
        acciones.add(botonVenta);
        acciones.add(botonCompra);
        cabecera.add(acciones, BorderLayout.SOUTH);
        raiz.add(cabecera, BorderLayout.NORTH);

        etiquetaAvisos.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        JPanel areaInventario = new JPanel(new BorderLayout(0, 6));
        areaInventario.setBackground(Color.WHITE);
        areaInventario.setBorder(BorderFactory.createTitledBorder("Inventario actual"));
        prepararTabla(tablaProductos);
        tablaProductos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        areaInventario.add(new JScrollPane(tablaProductos), BorderLayout.CENTER);
        areaInventario.add(etiquetaAvisos, BorderLayout.SOUTH);

        JPanel areaMovimientos = new JPanel(new BorderLayout());
        areaMovimientos.setBackground(Color.WHITE);
        areaMovimientos.setBorder(BorderFactory.createTitledBorder("Movimientos recientes"));
        prepararTabla(tablaMovimientos);
        areaMovimientos.add(new JScrollPane(tablaMovimientos), BorderLayout.CENTER);

        JSplitPane separador = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT, areaInventario, areaMovimientos);
        separador.setResizeWeight(0.65);
        separador.setBorder(null);
        raiz.add(separador, BorderLayout.CENTER);
    }

    private JPanel crearTarjeta(String titulo, JLabel valor) {
        JPanel tarjeta = new JPanel(new BorderLayout(0, 5));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 226, 233)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JLabel encabezado = new JLabel(titulo);
        encabezado.setForeground(new Color(95, 105, 117));
        valor.setFont(new Font("SansSerif", Font.BOLD, 19));
        valor.setForeground(COLOR_PRINCIPAL);
        tarjeta.add(encabezado, BorderLayout.NORTH);
        tarjeta.add(valor, BorderLayout.CENTER);
        return tarjeta;
    }

    private JButton crearBoton(String texto) {
        JButton boton = new JButton(texto);
        boton.setFocusPainted(false);
        return boton;
    }

    private void prepararTabla(JTable tabla) {
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(25);
        tabla.getTableHeader().setReorderingAllowed(false);
    }

    private void agregarProducto(ActionEvent evento) {
        JTextField campoNombre = new JTextField();
        JTextField campoPrecio = new JTextField();
        JTextField campoUmbral = new JTextField("5");
        Object[] campos = {
            "Nombre del producto:", campoNombre,
            "Precio de venta:", campoPrecio,
            "Avisar cuando queden (unidades):", campoUmbral
        };
        int resultado = JOptionPane.showConfirmDialog(
                this, campos, "Agregar producto", JOptionPane.OK_CANCEL_OPTION);
        if (resultado != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            String nombre = campoNombre.getText().trim();
            BigDecimal precio = leerDinero(campoPrecio.getText(), "precio de venta");
            int umbral = leerEntero(campoUmbral.getText(), "umbral de aviso");
            inventario.agregarProducto(nombre, precio, umbral);
            actualizarVista();
        } catch (IllegalArgumentException | java.io.IOException ex) {
            mostrarError(ex.getMessage());
        }
    }

    private void registrarVenta(ActionEvent evento) {
        Producto producto = productoSeleccionado();
        if (producto == null) {
            return;
        }
        String cantidadTexto = JOptionPane.showInputDialog(
                this, "Unidades a vender de " + producto.getNombre() + ":",
                "Registrar venta", JOptionPane.PLAIN_MESSAGE);
        if (cantidadTexto == null) {
            return;
        }
        try {
            inventario.registrarVenta(producto.getId(), leerEntero(cantidadTexto, "cantidad"));
            actualizarVista();
            Producto actualizado = buscarProducto(producto.getId());
            if (actualizado != null && actualizado.getExistencias() <= actualizado.getUmbralAviso()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Aviso de stock bajo: quedan " + actualizado.getExistencias()
                                + " unidades de " + actualizado.getNombre() + ".",
                        "Revisar inventario",
                        JOptionPane.WARNING_MESSAGE);
            }
        } catch (IllegalArgumentException | java.io.IOException ex) {
            mostrarError(ex.getMessage());
        }
    }

    private void registrarCompra(ActionEvent evento) {
        Producto producto = productoSeleccionado();
        if (producto == null) {
            return;
        }
        JTextField campoCantidad = new JTextField();
        JTextField campoCosto = new JTextField();
        Object[] campos = {
            "Unidades compradas de " + producto.getNombre() + ":", campoCantidad,
            "Costo de compra por unidad:", campoCosto
        };
        int resultado = JOptionPane.showConfirmDialog(
                this, campos, "Registrar compra", JOptionPane.OK_CANCEL_OPTION);
        if (resultado != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int cantidad = leerEntero(campoCantidad.getText(), "cantidad");
            BigDecimal costo = leerDinero(campoCosto.getText(), "costo de compra");
            inventario.registrarCompra(producto.getId(), cantidad, costo);
            actualizarVista();
        } catch (IllegalArgumentException | java.io.IOException ex) {
            mostrarError(ex.getMessage());
        }
    }

    private Producto productoSeleccionado() {
        int fila = tablaProductos.getSelectedRow();
        if (fila < 0) {
            mostrarError("Selecciona un producto de la tabla primero.");
            return null;
        }
        long id = ((Number) modeloProductos.getValueAt(
                tablaProductos.convertRowIndexToModel(fila), 0)).longValue();
        return buscarProducto(id);
    }

    private Producto buscarProducto(long id) {
        for (Producto producto : inventario.getProductos()) {
            if (producto.getId() == id) {
                return producto;
            }
        }
        return null;
    }

    private int leerEntero(String texto, String campo) {
        try {
            int valor = Integer.parseInt(texto.trim());
            if (valor < 0) {
                throw new NumberFormatException();
            }
            return valor;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " debe ser un número entero igual o mayor que cero.");
        }
    }

    private BigDecimal leerDinero(String texto, String campo) {
        try {
            BigDecimal valor = new BigDecimal(texto.trim().replace(',', '.')).setScale(
                    2, java.math.RoundingMode.HALF_UP);
            if (valor.signum() <= 0) {
                throw new NumberFormatException();
            }
            return valor;
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " debe ser un importe mayor que cero, por ejemplo 25.50.");
        }
    }

    private void actualizarVista() {
        List<Producto> productos = inventario.getProductos();
        modeloProductos.setRowCount(0);
        StringBuilder avisos = new StringBuilder();
        for (Producto producto : productos) {
            modeloProductos.addRow(new Object[] {
                producto.getId(),
                producto.getNombre(),
                formatoMoneda.format(producto.getPrecioVenta()),
                producto.getExistencias(),
                producto.getUmbralAviso()
            });
            if (producto.getExistencias() <= producto.getUmbralAviso()) {
                if (avisos.length() > 0) {
                    avisos.append("   |   ");
                }
                avisos.append(producto.getNombre())
                        .append(" (")
                        .append(producto.getExistencias())
                        .append(")");
            }
        }
        if (avisos.length() == 0) {
            etiquetaAvisos.setText("Sin avisos de stock bajo.");
            etiquetaAvisos.setForeground(new Color(42, 112, 67));
        } else {
            etiquetaAvisos.setText("Stock bajo: " + avisos);
            etiquetaAvisos.setForeground(new Color(170, 55, 42));
        }

        BigDecimal ventas = inventario.totalDelDia(Movimiento.Tipo.VENTA, LocalDate.now());
        BigDecimal compras = inventario.totalDelDia(Movimiento.Tipo.COMPRA, LocalDate.now());
        etiquetaVentas.setText(formatoMoneda.format(ventas));
        etiquetaCompras.setText(formatoMoneda.format(compras));
        etiquetaDiferencia.setText(formatoMoneda.format(ventas.subtract(compras)));

        modeloMovimientos.setRowCount(0);
        List<Movimiento> movimientos = inventario.getMovimientos();
        int limite = Math.min(100, movimientos.size());
        for (int i = 0; i < limite; i++) {
            Movimiento movimiento = movimientos.get(i);
            modeloMovimientos.addRow(new Object[] {
                movimiento.getFecha().format(FORMATO_FECHA),
                movimiento.getTipo() == Movimiento.Tipo.VENTA ? "Venta" : "Compra",
                movimiento.getNombreProducto(),
                movimiento.getCantidad(),
                formatoMoneda.format(movimiento.getPrecioUnitario()),
                formatoMoneda.format(movimiento.getTotal())
            });
        }
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(
                this, mensaje, "No se pudo completar la operación", JOptionPane.ERROR_MESSAGE);
    }
}
