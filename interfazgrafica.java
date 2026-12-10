import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;

public class interfazgrafica extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final Color AMARILLO = new Color(255, 230, 0);
    private static final Color AZUL = new Color(52, 131, 250);
    private static final Color VERDE = new Color(0, 166, 80);
    private static final Color ROJO = new Color(230, 57, 70);
    private static final Color NARANJA = new Color(255, 143, 0);
    private static final Color MORADO = new Color(123, 77, 214);
    private static final Color TEXTO = new Color(38, 38, 38);
    private static final Color GRIS = new Color(110, 110, 110);
    private static final Color FONDO = new Color(238, 238, 238);
    private static final Color BORDE = new Color(214, 214, 214);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String FAMILIA = elegirFuente();

    private final Inventario inventario;
    private final NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));

    private final DefaultTableModel modeloProductos = modelo("ID", "Producto", "Precio", "Existencias", "Avisar con");
    private final DefaultTableModel modeloCarrito = modelo("Producto", "Cant.", "Precio", "Subtotal");
    private final DefaultTableModel modeloMovimientos =
            modelo("Fecha", "Movimiento", "Producto", "Cantidad", "Precio unitario", "Total");
    private final JTable tablaVenta = new JTable(modeloProductos);
    private final JTable tablaInventario = new JTable(modeloProductos);
    private final JTable tablaCarrito = new JTable(modeloCarrito);
    private final JTable tablaMovimientos = new JTable(modeloMovimientos);
    private final TableRowSorter<DefaultTableModel> filtroVenta = new TableRowSorter<>(modeloProductos);
    private final TableRowSorter<DefaultTableModel> filtroInv = new TableRowSorter<>(modeloProductos);

    private final JTextField campoBusqueda = campo();
    private final JTextField campoExtra = campo();
    private final JTextField campoRecibido = campo();
    private final JComboBox<String> comboPago =
            new JComboBox<>(new String[] {"Efectivo", "Tarjeta", "Mercado Pago"});
    private final JLabel etiquetaSubtotal = new JLabel();
    private final JLabel etiquetaTotal = new JLabel();
    private final JLabel etiquetaCambio = new JLabel(" ");
    private final JLabel etiquetaVentas = new JLabel();
    private final JLabel etiquetaCompras = new JLabel();
    private final JLabel etiquetaDiferencia = new JLabel();
    private final JLabel etiquetaAvisos = new JLabel();

    private final Map<Long, Integer> carrito = new LinkedHashMap<>();
    private final List<Long> idsCarrito = new ArrayList<>();

    public interfazgrafica() throws java.io.IOException {
        super("Punto de venta");
        inventario = new Inventario();
        construirInterfaz();
        actualizarVista();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignorada) {
                // se usa el aspecto por defecto
            }
            for (String clave : new String[] {"Label.font", "TextField.font", "ComboBox.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "Button.font", "TabbedPane.font"}) {
                UIManager.put(clave, fuente(Font.PLAIN, 15));
            }
            try {
                new interfazgrafica().setVisible(true);
            } catch (java.io.IOException ex) {
                JOptionPane.showMessageDialog(null,
                        "No se pudieron cargar o guardar los datos locales:\n" + ex.getMessage(),
                        "Error de almacenamiento", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    // ---------- estilo ----------

    private static String elegirFuente() {
        Set<String> disponibles = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[] {"Segoe UI", "Helvetica Neue", "Roboto", "Arial"}) {
            if (disponibles.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    private static Font fuente(int estilo, int tamano) {
        return new Font(FAMILIA, estilo, tamano);
    }

    private static class BotonRedondo extends JButton {
        private static final long serialVersionUID = 1L;
        private final Color base;
        private boolean encima;

        BotonRedondo(String texto, Color base, Color letra) {
            super(texto);
            this.base = base;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setForeground(letra);
            setFont(fuente(Font.BOLD, 15));
            setBorder(BorderFactory.createEmptyBorder(11, 20, 11, 20));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { encima = true; repaint(); }
                @Override
                public void mouseExited(MouseEvent e) { encima = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = getModel().isPressed() ? base.darker().darker() : encima ? base.darker() : base;
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private JButton boton(String texto, Color fondo) {
        return new BotonRedondo(texto, fondo, Color.WHITE);
    }

    private static JTextField campo() {
        JTextField c = new JTextField();
        c.setFont(fuente(Font.PLAIN, 16));
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE), BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        return c;
    }

    private static JLabel etiqueta(String texto, int tamano, boolean negrita, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente(negrita ? Font.BOLD : Font.PLAIN, tamano));
        l.setForeground(color);
        return l;
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    // ---------- construcción ----------

    private void construirInterfaz() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1050, 700));
        setSize(1240, 820);
        setLocationRelativeTo(null);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(FONDO);
        setContentPane(raiz);

        JPanel cab = new JPanel(new BorderLayout());
        cab.setBackground(AMARILLO);
        cab.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        cab.add(etiqueta("Punto de venta", 24, true, TEXTO), BorderLayout.WEST);
        cab.add(etiqueta(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), 15, false, TEXTO),
                BorderLayout.EAST);
        raiz.add(cab, BorderLayout.NORTH);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(fuente(Font.BOLD, 15));
        pestanas.addTab("Vender", crearPanelVenta());
        pestanas.addTab("Inventario", crearPanelInventario());
        pestanas.addTab("Movimientos", crearPanelMovimientos());
        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        centro.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        centro.add(pestanas);
        raiz.add(centro, BorderLayout.CENTER);
    }

    private JPanel crearPanelVenta() {
        JPanel panel = new JPanel(new BorderLayout(14, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        panel.setBackground(FONDO);

        JPanel izq = tarjeta(new BorderLayout(0, 10));
        JPanel busqueda = new JPanel(new BorderLayout(0, 6));
        busqueda.setOpaque(false);
        busqueda.add(etiqueta("Buscar producto", 17, true, TEXTO), BorderLayout.NORTH);
        busqueda.add(campoBusqueda, BorderLayout.CENTER);
        campoBusqueda.getDocument().addDocumentListener(simple(this::filtrar));
        campoBusqueda.addActionListener(e -> {
            if (tablaVenta.getRowCount() >= 1) {
                if (tablaVenta.getSelectedRow() < 0) tablaVenta.setRowSelectionInterval(0, 0);
                agregarAlCarrito();
            }
        });
        izq.add(busqueda, BorderLayout.NORTH);
        prepararTabla(tablaVenta, filtroVenta, true);
        tablaVenta.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) agregarAlCarrito();
            }
        });
        izq.add(new JScrollPane(tablaVenta), BorderLayout.CENTER);
        JButton agregar = boton("Agregar al carrito", AZUL);
        agregar.addActionListener(e -> agregarAlCarrito());
        izq.add(agregar, BorderLayout.SOUTH);

        JPanel der = tarjeta(new BorderLayout(0, 8));
        der.setPreferredSize(new Dimension(430, 0));
        der.add(etiqueta("Carrito", 20, true, TEXTO), BorderLayout.NORTH);
        prepararTabla(tablaCarrito, null, false);
        JScrollPane scrollCarrito = new JScrollPane(tablaCarrito);
        scrollCarrito.setPreferredSize(new Dimension(100, 120));
        der.add(scrollCarrito, BorderLayout.CENTER);

        JPanel sur = new JPanel();
        sur.setOpaque(false);
        sur.setLayout(new BoxLayout(sur, BoxLayout.Y_AXIS));
        JPanel ajustes = new JPanel(new GridLayout(1, 2, 8, 0));
        ajustes.setOpaque(false);
        JButton mas = boton("+ Agregar uno", VERDE);
        JButton quitar = boton("Quitar", ROJO);
        mas.addActionListener(e -> cambiarCantidad(1));
        quitar.addActionListener(e -> cambiarCantidad(Integer.MIN_VALUE));
        ajustes.add(mas);
        ajustes.add(quitar);
        sur.add(ajustes);
        sur.add(Box.createVerticalStrut(10));

        sur.add(fila(etiqueta("Total de lo vendido", 15, false, GRIS), etiquetaSubtotal));
        etiquetaSubtotal.setFont(fuente(Font.BOLD, 20));
        etiquetaSubtotal.setForeground(TEXTO);
        sur.add(Box.createVerticalStrut(6));
        sur.add(izquierda(etiqueta("Cuenta extra a restar (opcional)", 15, false, GRIS)));
        sur.add(campoExtra);
        campoExtra.getDocument().addDocumentListener(simple(this::actualizarTotales));
        sur.add(Box.createVerticalStrut(8));
        sur.add(izquierda(etiqueta("Total a cobrar", 15, false, GRIS)));
        etiquetaTotal.setFont(fuente(Font.BOLD, 34));
        etiquetaTotal.setForeground(VERDE);
        sur.add(izquierda(etiquetaTotal));
        sur.add(Box.createVerticalStrut(8));

        sur.add(izquierda(etiqueta("Medio de pago", 15, false, GRIS)));
        comboPago.setFont(fuente(Font.PLAIN, 15));
        sur.add(comboPago);
        sur.add(Box.createVerticalStrut(6));
        sur.add(izquierda(etiqueta("Monto recibido (efectivo)", 15, false, GRIS)));
        sur.add(campoRecibido);
        etiquetaCambio.setFont(fuente(Font.BOLD, 16));
        sur.add(Box.createVerticalStrut(4));
        sur.add(izquierda(etiquetaCambio));
        sur.add(Box.createVerticalStrut(8));
        comboPago.addActionListener(e -> {
            campoRecibido.setEnabled(comboPago.getSelectedIndex() == 0);
            actualizarTotales();
        });
        campoRecibido.getDocument().addDocumentListener(simple(this::actualizarTotales));

        JButton cobrar = boton("Cobrar", VERDE);
        cobrar.setFont(fuente(Font.BOLD, 18));
        cobrar.addActionListener(e -> cobrar());
        JButton vaciar = boton("Vaciar carrito", NARANJA);
        vaciar.addActionListener(e -> {
            carrito.clear();
            campoRecibido.setText("");
            campoExtra.setText("");
            actualizarCarrito();
        });
        JPanel botones = new JPanel(new GridLayout(2, 1, 0, 6));
        botones.setOpaque(false);
        botones.add(cobrar);
        botones.add(vaciar);
        sur.add(botones);
        der.add(sur, BorderLayout.SOUTH);

        panel.add(izq, BorderLayout.CENTER);
        panel.add(der, BorderLayout.EAST);
        return panel;
    }

    private JPanel crearPanelInventario() {
        JPanel panel = tarjeta(new BorderLayout(0, 10));
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        barra.setOpaque(false);
        JButton nuevo = boton("+ Agregar producto", AZUL);
        nuevo.addActionListener(e -> agregarProducto());
        JButton editar = boton("Editar producto", NARANJA);
        editar.addActionListener(e -> editarProducto());
        barra.add(nuevo);
        barra.add(Box.createHorizontalStrut(10));
        barra.add(editar);
        panel.add(barra, BorderLayout.NORTH);
        prepararTabla(tablaInventario, filtroInv, true);
        panel.add(new JScrollPane(tablaInventario), BorderLayout.CENTER);
        etiquetaAvisos.setFont(fuente(Font.BOLD, 15));
        etiquetaAvisos.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 4));
        panel.add(etiquetaAvisos, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearPanelMovimientos() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JPanel resumen = new JPanel(new GridLayout(1, 3, 12, 0));
        resumen.setOpaque(false);
        resumen.add(crearResumen("Ventas de hoy", etiquetaVentas, VERDE));
        resumen.add(crearResumen("Compras de hoy", etiquetaCompras, ROJO));
        resumen.add(crearResumen("Ventas − compras", etiquetaDiferencia, AZUL));
        panel.add(resumen, BorderLayout.NORTH);
        JPanel lista = tarjeta(new BorderLayout());
        prepararTabla(tablaMovimientos, null, false);
        lista.add(new JScrollPane(tablaMovimientos));
        panel.add(lista, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearResumen(String titulo, JLabel valor, Color color) {
        JPanel t = tarjeta(new BorderLayout(0, 4));
        t.add(etiqueta(titulo, 15, false, GRIS), BorderLayout.NORTH);
        valor.setFont(fuente(Font.BOLD, 26));
        valor.setForeground(color);
        t.add(valor, BorderLayout.CENTER);
        return t;
    }

    // ---------- utilidades de interfaz ----------

    private static DocumentListener simple(Runnable accion) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { accion.run(); }
            public void removeUpdate(DocumentEvent e) { accion.run(); }
            public void changedUpdate(DocumentEvent e) { accion.run(); }
        };
    }

    private JPanel tarjeta(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE), BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        return p;
    }

    private JComponent izquierda(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c, BorderLayout.WEST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height + 2));
        return p;
    }

    private JComponent fila(JComponent izq, JComponent der) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(izq, BorderLayout.WEST);
        p.add(der, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        return p;
    }

    private void prepararTabla(JTable tabla, TableRowSorter<DefaultTableModel> sorter, boolean productos) {
        tabla.setRowHeight(36);
        tabla.setFont(fuente(Font.PLAIN, 15));
        tabla.setFillsViewportHeight(true);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(new Color(235, 235, 235));
        tabla.setSelectionBackground(new Color(255, 245, 140));
        tabla.setSelectionForeground(TEXTO);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setFont(fuente(Font.BOLD, 14));
        tabla.getTableHeader().setPreferredSize(new Dimension(100, 36));
        if (sorter != null) tabla.setRowSorter(sorter);
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                    boolean foco, int fila, int col) {
                super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(col == 0 ? LEFT : CENTER);
                setForeground(TEXTO);
                if (productos && !sel) {
                    int m = t.convertRowIndexToModel(fila);
                    int stock = (Integer) modeloProductos.getValueAt(m, 3);
                    int umbral = (Integer) modeloProductos.getValueAt(m, 4);
                    if (stock <= umbral) setForeground(ROJO);
                }
                return this;
            }
        });
        if (productos) {
            // El ID se oculta, pero sigue en el modelo para identificar el producto.
            tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        }
    }

    private void filtrar() {
        String t = campoBusqueda.getText().trim();
        filtroVenta.setRowFilter(t.isEmpty() ? null
                : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(t), 1));
    }

    // ---------- carrito y cobro ----------

    private Producto buscarProducto(long id) {
        for (Producto p : inventario.getProductos()) {
            if (p.getId() == id) return p;
        }
        return null;
    }

    private Producto productoDe(JTable tabla) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            mostrarError("Selecciona un producto de la tabla primero.");
            return null;
        }
        long id = ((Number) modeloProductos.getValueAt(tabla.convertRowIndexToModel(fila), 0)).longValue();
        return buscarProducto(id);
    }

    private void agregarAlCarrito() {
        Producto p = productoDe(tablaVenta);
        if (p == null) return;
        int actual = carrito.getOrDefault(p.getId(), 0);
        if (actual + 1 > p.getExistencias()) {
            mostrarError("No hay más existencias de " + p.getNombre() + ". Disponibles: "
                    + p.getExistencias() + ".");
            return;
        }
        carrito.put(p.getId(), actual + 1);
        actualizarCarrito();
        campoBusqueda.requestFocusInWindow();
        campoBusqueda.selectAll();
    }

    private void cambiarCantidad(int delta) {
        int fila = tablaCarrito.getSelectedRow();
        if (fila < 0) {
            mostrarError("Selecciona un artículo del carrito.");
            return;
        }
        long id = idsCarrito.get(fila);
        Producto p = buscarProducto(id);
        int nueva = delta == Integer.MIN_VALUE ? 0 : carrito.get(id) + delta;
        if (p != null && nueva > p.getExistencias()) {
            mostrarError("Solo hay " + p.getExistencias() + " unidades disponibles.");
            return;
        }
        if (nueva <= 0) carrito.remove(id);
        else carrito.put(id, nueva);
        actualizarCarrito();
        if (fila < tablaCarrito.getRowCount()) tablaCarrito.setRowSelectionInterval(fila, fila);
    }

    private BigDecimal subtotalCarrito() {
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> e : carrito.entrySet()) {
            Producto p = buscarProducto(e.getKey());
            if (p != null) total = total.add(p.getPrecioVenta().multiply(BigDecimal.valueOf(e.getValue())));
        }
        return total;
    }

    /** Cuenta extra escrita por el usuario; vacío equivale a cero. */
    private BigDecimal leerExtra() {
        String t = campoExtra.getText().trim();
        if (t.isEmpty()) return BigDecimal.ZERO;
        try {
            BigDecimal v = new BigDecimal(t.replace(',', '.')).setScale(2, RoundingMode.HALF_UP);
            if (v.signum() < 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException("La cuenta extra debe ser un importe válido, por ejemplo 20.00.");
        }
    }

    private BigDecimal totalACobrar() {
        BigDecimal total = subtotalCarrito().subtract(leerExtra());
        if (total.signum() < 0) {
            throw new IllegalArgumentException("La cuenta extra no puede ser mayor que el total vendido.");
        }
        return total;
    }

    private void actualizarCarrito() {
        modeloCarrito.setRowCount(0);
        idsCarrito.clear();
        for (Map.Entry<Long, Integer> e : carrito.entrySet()) {
            Producto p = buscarProducto(e.getKey());
            if (p == null) continue;
            idsCarrito.add(p.getId());
            modeloCarrito.addRow(new Object[] {p.getNombre(), e.getValue(),
                moneda.format(p.getPrecioVenta()),
                moneda.format(p.getPrecioVenta().multiply(BigDecimal.valueOf(e.getValue())))});
        }
        actualizarTotales();
    }

    private void actualizarTotales() {
        etiquetaSubtotal.setText(moneda.format(subtotalCarrito()));
        etiquetaCambio.setText(" ");
        BigDecimal total;
        try {
            total = totalACobrar();
        } catch (IllegalArgumentException ex) {
            etiquetaTotal.setText("—");
            etiquetaCambio.setForeground(ROJO);
            etiquetaCambio.setText(ex.getMessage());
            return;
        }
        etiquetaTotal.setText(moneda.format(total));
        if (comboPago.getSelectedIndex() != 0 || campoRecibido.getText().trim().isEmpty()) return;
        try {
            BigDecimal dif = new BigDecimal(campoRecibido.getText().trim().replace(',', '.')).subtract(total);
            if (dif.signum() >= 0) {
                etiquetaCambio.setForeground(VERDE);
                etiquetaCambio.setText("Cambio: " + moneda.format(dif));
            } else {
                etiquetaCambio.setForeground(ROJO);
                etiquetaCambio.setText("Faltan: " + moneda.format(dif.negate()));
            }
        } catch (NumberFormatException ex) {
            etiquetaCambio.setForeground(ROJO);
            etiquetaCambio.setText("Monto no válido");
        }
    }

    private void cobrar() {
        if (carrito.isEmpty()) {
            mostrarError("El carrito está vacío.");
            return;
        }
        BigDecimal total;
        BigDecimal cambio = BigDecimal.ZERO;
        try {
            total = totalACobrar();
            if (comboPago.getSelectedIndex() == 0) {
                BigDecimal recibido = leerDinero(campoRecibido.getText(), "monto recibido");
                if (recibido.compareTo(total) < 0) {
                    mostrarError("El monto recibido es menor al total.");
                    return;
                }
                cambio = recibido.subtract(total);
            }
        } catch (IllegalArgumentException ex) {
            mostrarError(ex.getMessage());
            return;
        }
        BigDecimal extra = leerExtra();
        for (Map.Entry<Long, Integer> e : carrito.entrySet()) {
            Producto p = buscarProducto(e.getKey());
            if (p == null || e.getValue() > p.getExistencias()) {
                mostrarError("Las existencias cambiaron. Revisa el carrito.");
                return;
            }
        }
        BigDecimal subtotal = subtotalCarrito();
        List<String> bajos = new ArrayList<>();
        try {
            for (Map.Entry<Long, Integer> e : new ArrayList<>(carrito.entrySet())) {
                inventario.registrarVenta(e.getKey(), e.getValue());
                carrito.remove(e.getKey());
                Producto p = buscarProducto(e.getKey());
                if (p != null && p.getExistencias() <= p.getUmbralAviso()) {
                    bajos.add(p.getNombre() + " (" + p.getExistencias() + ")");
                }
            }
        } catch (IllegalArgumentException | java.io.IOException ex) {
            actualizarVista();
            mostrarError("La venta quedó incompleta: " + ex.getMessage());
            return;
        }
        String msg = "Total vendido: " + moneda.format(subtotal);
        if (extra.signum() > 0) msg += "\nCuenta extra restada: " + moneda.format(extra);
        msg += "\nTotal cobrado: " + moneda.format(total) + "\nMedio de pago: " + comboPago.getSelectedItem();
        if (comboPago.getSelectedIndex() == 0) msg += "\nCambio: " + moneda.format(cambio);
        if (!bajos.isEmpty()) msg += "\n\nStock bajo: " + String.join(", ", bajos);
        campoRecibido.setText("");
        campoExtra.setText("");
        actualizarVista();
        JOptionPane.showMessageDialog(this, msg, "Venta registrada", JOptionPane.INFORMATION_MESSAGE);
    }

    // ---------- inventario ----------

    private void agregarProducto() {
        JTextField nombre = campo();
        JTextField precio = campo();
        JTextField cantidad = campo();
        JTextField umbral = campo();
        umbral.setText("5");
        Object[] campos = {
            "Nombre del producto:", nombre,
            "Precio de venta:", precio,
            "¿Cuántas piezas de este producto vas a poner?", cantidad,
            "Avisar cuando queden (unidades):", umbral};
        if (JOptionPane.showConfirmDialog(this, campos, "Agregar producto",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            inventario.agregarProducto(nombre.getText().trim(),
                    leerDinero(precio.getText(), "precio de venta"),
                    leerEntero(umbral.getText(), "umbral de aviso"),
                    leerEntero(cantidad.getText(), "cantidad de piezas"));
            actualizarVista();
        } catch (IllegalArgumentException | java.io.IOException ex) {
            mostrarError(ex.getMessage());
        }
    }

    private void editarProducto() {
        Producto p = productoDe(tablaInventario);
        if (p == null) return;
        JTextField nombre = campo();
        JTextField precio = campo();
        JTextField existencias = campo();
        JTextField umbral = campo();
        nombre.setText(p.getNombre());
        precio.setText(p.getPrecioVenta().toPlainString());
        existencias.setText(String.valueOf(p.getExistencias()));
        umbral.setText(String.valueOf(p.getUmbralAviso()));
        Object[] campos = {
            "Nombre del producto:", nombre,
            "Precio de venta:", precio,
            "Existencias (piezas disponibles):", existencias,
            "Avisar cuando queden (unidades):", umbral};
        if (JOptionPane.showConfirmDialog(this, campos, "Editar producto",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            inventario.editarProducto(p.getId(), nombre.getText().trim(),
                    leerDinero(precio.getText(), "precio de venta"),
                    leerEntero(umbral.getText(), "umbral de aviso"),
                    leerEntero(existencias.getText(), "existencias"));
            actualizarVista();
        } catch (IllegalArgumentException | java.io.IOException ex) {
            mostrarError(ex.getMessage());
        }
    }

    private int leerEntero(String texto, String campo) {
        try {
            int v = Integer.parseInt(texto.trim());
            if (v < 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " debe ser un número entero igual o mayor que cero.");
        }
    }

    private BigDecimal leerDinero(String texto, String campo) {
        try {
            BigDecimal v = new BigDecimal(texto.trim().replace(',', '.')).setScale(2, RoundingMode.HALF_UP);
            if (v.signum() <= 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " debe ser un importe mayor que cero, por ejemplo 25.50.");
        }
    }

    // ---------- refresco ----------

    private void actualizarVista() {
        modeloProductos.setRowCount(0);
        StringBuilder avisos = new StringBuilder();
        for (Producto p : inventario.getProductos()) {
            modeloProductos.addRow(new Object[] {p.getId(), p.getNombre(), moneda.format(p.getPrecioVenta()),
                p.getExistencias(), p.getUmbralAviso()});
            if (p.getExistencias() <= p.getUmbralAviso()) {
                if (avisos.length() > 0) avisos.append("   |   ");
                avisos.append(p.getNombre()).append(" (").append(p.getExistencias()).append(")");
            }
        }
        if (avisos.length() == 0) {
            etiquetaAvisos.setText("Sin avisos de stock bajo.");
            etiquetaAvisos.setForeground(VERDE);
        } else {
            etiquetaAvisos.setText("Stock bajo: " + avisos);
            etiquetaAvisos.setForeground(ROJO);
        }

        BigDecimal ventas = inventario.totalDelDia(Movimiento.Tipo.VENTA, LocalDate.now());
        BigDecimal compras = inventario.totalDelDia(Movimiento.Tipo.COMPRA, LocalDate.now());
        etiquetaVentas.setText(moneda.format(ventas));
        etiquetaCompras.setText(moneda.format(compras));
        etiquetaDiferencia.setText(moneda.format(ventas.subtract(compras)));

        modeloMovimientos.setRowCount(0);
        List<Movimiento> movs = inventario.getMovimientos();
        for (int i = 0; i < Math.min(200, movs.size()); i++) {
            Movimiento m = movs.get(i);
            modeloMovimientos.addRow(new Object[] {m.getFecha().format(FORMATO_FECHA),
                m.getTipo() == Movimiento.Tipo.VENTA ? "Venta" : "Compra", m.getNombreProducto(),
                m.getCantidad(), moneda.format(m.getPrecioUnitario()), moneda.format(m.getTotal())});
        }
        for (Iterator<Map.Entry<Long, Integer>> it = carrito.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Long, Integer> e = it.next();
            Producto p = buscarProducto(e.getKey());
            if (p == null || p.getExistencias() == 0) it.remove();
            else if (e.getValue() > p.getExistencias()) e.setValue(p.getExistencias());
        }
        actualizarCarrito();
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "No se pudo completar la operación",
                JOptionPane.ERROR_MESSAGE);
    }
}