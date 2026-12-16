import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class interfazgrafica extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final Color AMARILLO = new Color(255, 230, 0);
    private static final Color AZUL = new Color(52, 131, 250);
    private static final Color VERDE = new Color(0, 166, 80);
    private static final Color ROJO = new Color(230, 57, 70);
    private static final Color NARANJA = new Color(255, 143, 0);
    private static final Color MORADO = new Color(123, 77, 214);
    private static final Color GRIS_BTN = new Color(140, 148, 160);
    private static final Color TEXTO = new Color(38, 38, 38);
    private static final Color GRIS = new Color(110, 110, 110);
    private static final Color FONDO = new Color(238, 238, 238);
    private static final Color BORDE = new Color(214, 214, 214);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final String FAMILIA = elegirFuente();

    private final Inventario inventario;
    private final NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));

    private final DefaultTableModel modeloProductos = modelo("ID", "Producto", "Precio", "Existencias", "Avisar con");
    private final DefaultTableModel modeloCarrito = modelo("Producto", "Cantidad", "Precio", "Subtotal");
    private final DefaultTableModel modeloDia = modelo("Fecha", "Producto", "Cantidad", "Precio unitario", "Total");
    private final DefaultTableModel modeloCierres =
            modelo("Día", "Hora de cierre", "Total vendido", "Cuenta extra", "Quedó en caja");
    private final DefaultTableModel modeloDetalle = modelo("Fecha", "Producto", "Cantidad", "Precio unitario", "Total");
    private final JTable tablaVenta = new JTable(modeloProductos);
    private final JTable tablaInventario = new JTable(modeloProductos);
    private final JTable tablaCarrito = new JTable(modeloCarrito);
    private final JTable tablaDia = new JTable(modeloDia);
    private final JTable tablaCierres = new JTable(modeloCierres);
    private final JTable tablaDetalle = new JTable(modeloDetalle);
    private final TableRowSorter<DefaultTableModel> filtroVenta = new TableRowSorter<>(modeloProductos);
    private final TableRowSorter<DefaultTableModel> filtroInv = new TableRowSorter<>(modeloProductos);

    private final JTextField campoBusqueda = campo();
    private final JTextField campoRecibido = campo();
    private final JTextField campoCuentaExtra = campo();
    private final JComboBox<String> comboPago =
            new JComboBox<>(new String[] {"Efectivo", "Tarjeta", "Mercado Pago"});
    private final JLabel etiquetaTotal = new JLabel();
    private final JLabel etiquetaCambio = new JLabel(" ");
    private final JLabel etiquetaAvisos = new JLabel();
    private final JLabel etiquetaVendidoDia = new JLabel();
    private final JLabel etiquetaQuedo = new JLabel();
    private final JLabel etiquetaTituloDetalle = etiqueta("Detalle del cierre", 22, true, TEXTO);
    private final JLabel etiquetaResumenDetalle = etiqueta(" ", 18, true, TEXTO);

    private final CardLayout cartasMov = new CardLayout();
    private final JPanel contenedorMov = new JPanel(cartasMov);

    private final JPanel selectorPeriodo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel etiquetaRango = etiqueta(" ", 16, true, TEXTO);
    private final JLabel etiquetaMas = etiqueta("—", 22, true, VERDE);
    private final JLabel etiquetaMasDet = etiqueta(" ", 14, false, GRIS);
    private final JLabel etiquetaMenos = etiqueta("—", 22, true, ROJO);
    private final JLabel etiquetaMenosDet = etiqueta(" ", 14, false, GRIS);
    private final PanelBarras panelBarras = new PanelBarras();
    private int periodo = 0;       // 0 semana, 1 mes, 2 año
    private int desplazamiento = 0; // 0 = actual, -1 = anterior...

    private final Map<Long, BigDecimal> carrito = new LinkedHashMap<>();
    private final List<Long> idsCarrito = new ArrayList<>();
    private List<Producto> filasProductos = new ArrayList<>();
    private List<CierreCaja> filasCierres = new ArrayList<>();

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

        BotonRedondo(String texto, Color base) {
            super(texto);
            this.base = base;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setForeground(Color.WHITE);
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
            g2.setColor(getModel().isPressed() ? base.darker().darker() : encima ? base.darker() : base);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class Barra {
        final String nombre;
        final BigDecimal monto;
        final String valor;

        Barra(String nombre, BigDecimal monto, String valor) {
            this.nombre = nombre;
            this.monto = monto;
            this.valor = valor;
        }
    }

    private static class PanelBarras extends JPanel {
        private static final long serialVersionUID = 1L;
        private List<Barra> barras = new ArrayList<>();

        PanelBarras() {
            setBackground(Color.WHITE);
        }

        void setBarras(List<Barra> nuevas) {
            barras = nuevas;
            setPreferredSize(new Dimension(600, Math.max(120, nuevas.size() * 46 + 20)));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(fuente(Font.PLAIN, 14));
            FontMetrics fm = g2.getFontMetrics();
            if (barras.isEmpty()) {
                g2.setColor(GRIS);
                g2.drawString("Aún no hay productos en el inventario.", 16, 30);
                g2.dispose();
                return;
            }
            BigDecimal max = BigDecimal.ZERO;
            for (Barra b : barras) max = max.max(b.monto);
            int izq = 200;
            int ancho = Math.max(60, getWidth() - izq - 240);
            for (int i = 0; i < barras.size(); i++) {
                Barra b = barras.get(i);
                int y = 14 + i * 46;
                String n = b.nombre;
                while (n.length() > 1 && fm.stringWidth(n) > izq - 24) n = n.substring(0, n.length() - 1);
                if (!n.equals(b.nombre)) n += "…";
                g2.setColor(TEXTO);
                g2.drawString(n, 14, y + 20);
                g2.setColor(new Color(240, 240, 240));
                g2.fillRoundRect(izq, y, ancho, 28, 10, 10);
                if (b.monto.signum() > 0) {
                    int largo = b.monto.multiply(BigDecimal.valueOf(ancho))
                            .divide(max, 0, RoundingMode.HALF_UP).intValue();
                    Color c = i == 0 ? VERDE : (i == barras.size() - 1 && barras.size() > 1) ? ROJO : AZUL;
                    g2.setColor(c);
                    g2.fillRoundRect(izq, y, Math.max(largo, 8), 28, 10, 10);
                }
                g2.setColor(b.monto.signum() > 0 ? TEXTO : ROJO);
                g2.drawString(b.valor, izq + ancho + 12, y + 20);
            }
            g2.dispose();
        }
    }

    private JButton boton(String texto, Color fondo) {
        return new BotonRedondo(texto, fondo);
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
                setHorizontalAlignment(CENTER);
                setForeground(TEXTO);
                if (productos && !sel) {
                    int m = t.convertRowIndexToModel(fila);
                    if (m < filasProductos.size()) {
                        Producto p = filasProductos.get(m);
                        if (p.getExistencias().compareTo(p.getUmbralAviso()) <= 0) setForeground(ROJO);
                    }
                }
                return this;
            }
        });
        if (productos) {
            // El ID se oculta, pero sigue en el modelo.
            tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        }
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
        cab.add(etiqueta(LocalDate.now().format(FORMATO_DIA), 15, false, TEXTO), BorderLayout.EAST);
        raiz.add(cab, BorderLayout.NORTH);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(fuente(Font.BOLD, 15));
        pestanas.addTab("Vender", crearPanelVenta());
        pestanas.addTab("Inventario", crearPanelInventario());
        pestanas.addTab("Movimientos", crearPanelMovimientos());
        pestanas.addTab("Gráfico", crearPanelGrafico());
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
        JButton quitar = boton("Quitar", ROJO);
        JButton vaciar = boton("Vaciar carrito", NARANJA);
        quitar.addActionListener(e -> quitarDelCarrito());
        vaciar.addActionListener(e -> {
            carrito.clear();
            campoRecibido.setText("");
            actualizarCarrito();
        });
        ajustes.add(quitar);
        ajustes.add(vaciar);
        sur.add(ajustes);
        sur.add(Box.createVerticalStrut(12));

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
        sur.add(cobrar);
        der.add(sur, BorderLayout.SOUTH);

        panel.add(izq, BorderLayout.CENTER);
        panel.add(der, BorderLayout.EAST);
        return panel;
    }

    private JPanel crearPanelInventario() {
        JPanel panel = tarjeta(new BorderLayout(0, 10));
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        barra.setOpaque(false);
        JButton nuevo = boton("+ Agregar producto", AZUL);
        JButton editar = boton("Editar producto", NARANJA);
        JButton eliminar = boton("Eliminar producto", ROJO);
        nuevo.addActionListener(e -> dialogoProducto(null));
        editar.addActionListener(e -> {
            Producto p = productoDe(tablaInventario);
            if (p != null) dialogoProducto(p);
        });
        eliminar.addActionListener(e -> eliminarProducto());
        barra.add(nuevo);
        barra.add(editar);
        barra.add(eliminar);
        panel.add(barra, BorderLayout.NORTH);
        prepararTabla(tablaInventario, filtroInv, true);
        panel.add(new JScrollPane(tablaInventario), BorderLayout.CENTER);
        etiquetaAvisos.setFont(fuente(Font.BOLD, 15));
        etiquetaAvisos.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 4));
        panel.add(etiquetaAvisos, BorderLayout.SOUTH);
        return panel;
    }

    // ---------- movimientos (menú, ventas del día, cierres, detalle) ----------

    private JPanel crearPanelMovimientos() {
        contenedorMov.setBackground(FONDO);
        contenedorMov.add(crearMenuMovimientos(), "menu");
        contenedorMov.add(crearPaginaDia(), "dia");
        contenedorMov.add(crearPaginaCierres(), "cierres");
        contenedorMov.add(crearPaginaDetalle(), "detalle");
        return contenedorMov;
    }

    private JPanel crearMenuMovimientos() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(FONDO);
        JPanel fila = new JPanel(new GridLayout(1, 2, 20, 0));
        fila.setOpaque(false);
        fila.add(botonGrande("Ventas del día", "Lo que llevas vendido y el cierre de caja", AZUL, "dia"));
        fila.add(botonGrande("Cierres de caja", "Consulta lo vendido en días anteriores", MORADO, "cierres"));
        fila.setPreferredSize(new Dimension(760, 170));
        p.add(fila);
        return p;
    }

    private JButton botonGrande(String titulo, String sub, Color color, String carta) {
        JButton b = boton("<html><div style='text-align:center'><span style='font-size:22px'>" + titulo
                + "</span><br><br><span style='font-size:13px'>" + sub + "</span></div></html>", color);
        b.addActionListener(e -> cartasMov.show(contenedorMov, carta));
        return b;
    }

    private JPanel pagina(JLabel titulo, String volverA, JComponent cuerpo) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(FONDO);
        p.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JPanel barra = new JPanel(new BorderLayout(16, 0));
        barra.setOpaque(false);
        JButton atras = boton("← Regresar", MORADO);
        atras.addActionListener(e -> cartasMov.show(contenedorMov, volverA));
        barra.add(atras, BorderLayout.WEST);
        barra.add(titulo, BorderLayout.CENTER);
        p.add(barra, BorderLayout.NORTH);
        p.add(cuerpo, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPaginaDia() {
        JPanel cuerpo = tarjeta(new BorderLayout(0, 10));
        prepararTabla(tablaDia, null, false);
        cuerpo.add(new JScrollPane(tablaDia), BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        pie.setOpaque(false);
        etiquetaVendidoDia.setFont(fuente(Font.BOLD, 20));
        etiquetaVendidoDia.setForeground(TEXTO);
        etiquetaQuedo.setFont(fuente(Font.BOLD, 20));
        campoCuentaExtra.setPreferredSize(new Dimension(150, 42));
        campoCuentaExtra.getDocument().addDocumentListener(simple(this::actualizarCaja));
        JButton cerrar = boton("Cerrar caja", ROJO);
        cerrar.addActionListener(e -> cerrarCaja());
        pie.add(etiqueta("Total vendido:", 16, false, GRIS));
        pie.add(etiquetaVendidoDia);
        pie.add(etiqueta("Cuenta extra:", 16, false, GRIS));
        pie.add(campoCuentaExtra);
        pie.add(etiqueta("Queda en caja:", 16, false, GRIS));
        pie.add(etiquetaQuedo);
        pie.add(cerrar);
        cuerpo.add(pie, BorderLayout.SOUTH);
        return pagina(etiqueta("Ventas del día", 22, true, TEXTO), "menu", cuerpo);
    }

    private JPanel crearPaginaCierres() {
        JPanel cuerpo = tarjeta(new BorderLayout(0, 8));
        cuerpo.add(etiqueta("Haz clic en un cierre para ver lo que se vendió ese día.", 14, false, GRIS),
                BorderLayout.NORTH);
        prepararTabla(tablaCierres, null, false);
        tablaCierres.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tablaCierres.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tablaCierres.rowAtPoint(e.getPoint());
                if (fila >= 0 && fila < filasCierres.size()) abrirCierre(filasCierres.get(fila));
            }
        });
        cuerpo.add(new JScrollPane(tablaCierres), BorderLayout.CENTER);
        return pagina(etiqueta("Cierres de caja", 22, true, TEXTO), "menu", cuerpo);
    }

    private JPanel crearPaginaDetalle() {
        JPanel cuerpo = tarjeta(new BorderLayout(0, 10));
        prepararTabla(tablaDetalle, null, false);
        cuerpo.add(new JScrollPane(tablaDetalle), BorderLayout.CENTER);
        cuerpo.add(etiquetaResumenDetalle, BorderLayout.SOUTH);
        return pagina(etiquetaTituloDetalle, "cierres", cuerpo);
    }

    private void abrirCierre(CierreCaja c) {
        etiquetaTituloDetalle.setText("Cierre del " + c.getFecha().format(FORMATO_FECHA));
        llenarVentas(modeloDetalle, inventario.ventasDeCierre(c));
        etiquetaResumenDetalle.setText("Vendido " + moneda.format(c.getTotalVentas())
                + "   −   Cuenta extra " + moneda.format(c.getCuentaExtra())
                + "   =   Quedó en caja " + moneda.format(c.getNeto()));
        cartasMov.show(contenedorMov, "detalle");
    }

    private void llenarVentas(DefaultTableModel modelo, List<Movimiento> ventas) {
        modelo.setRowCount(0);
        for (Movimiento m : ventas) {
            modelo.addRow(new Object[] {m.getFecha().format(FORMATO_FECHA), m.getNombreProducto(),
                m.getUnidad().formato(m.getCantidad()), moneda.format(m.getPrecioUnitario()),
                moneda.format(m.getTotal())});
        }
    }

    private BigDecimal leerExtra() {
        String t = campoCuentaExtra.getText().trim();
        if (t.isEmpty()) return BigDecimal.ZERO;
        try {
            BigDecimal v = new BigDecimal(t.replace(',', '.')).setScale(2, RoundingMode.HALF_UP);
            if (v.signum() < 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException("La cuenta extra debe ser un importe válido, por ejemplo 20.00.");
        }
    }

    private void actualizarCaja() {
        BigDecimal total = Inventario.total(inventario.ventasAbiertas());
        etiquetaVendidoDia.setText(moneda.format(total));
        try {
            BigDecimal resto = total.subtract(leerExtra());
            etiquetaQuedo.setText(moneda.format(resto));
            etiquetaQuedo.setForeground(resto.signum() < 0 ? ROJO : VERDE);
        } catch (IllegalArgumentException ex) {
            etiquetaQuedo.setText("Importe no válido");
            etiquetaQuedo.setForeground(ROJO);
        }
    }

    private void cerrarCaja() {
        try {
            BigDecimal extra = leerExtra();
            BigDecimal total = Inventario.total(inventario.ventasAbiertas());
            if (total.signum() == 0) {
                mostrarError("No hay ventas para cerrar la caja.");
                return;
            }
            if (extra.compareTo(total) > 0) {
                mostrarError("La cuenta extra no puede ser mayor que lo vendido.");
                return;
            }
            String msg = "Total vendido: " + moneda.format(total) + "\nCuenta extra: " + moneda.format(extra)
                    + "\nQuedará en caja: " + moneda.format(total.subtract(extra));
            if (JOptionPane.showConfirmDialog(this, msg + "\n\n¿Cerrar la caja?", "Cerrar caja",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            inventario.cerrarCaja(extra);
            campoCuentaExtra.setText("");
            actualizarVista();
            JOptionPane.showMessageDialog(this, "Caja cerrada.\n" + msg, "Cierre guardado",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | java.io.IOException ex) {
            mostrarError(ex.getMessage());
        }
    }

    // ---------- gráfico ----------

    private JPanel crearPanelGrafico() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel arriba = new JPanel(new BorderLayout(0, 12));
        arriba.setOpaque(false);
        JPanel controles = new JPanel(new BorderLayout(16, 0));
        controles.setOpaque(false);
        selectorPeriodo.setOpaque(false);
        JPanel navegacion = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        navegacion.setOpaque(false);
        JButton anterior = boton("◀", GRIS_BTN);
        JButton siguiente = boton("▶", GRIS_BTN);
        anterior.addActionListener(e -> { desplazamiento--; actualizarGrafico(); });
        siguiente.addActionListener(e -> { if (desplazamiento < 0) desplazamiento++; actualizarGrafico(); });
        navegacion.add(anterior);
        navegacion.add(etiquetaRango);
        navegacion.add(siguiente);
        controles.add(selectorPeriodo, BorderLayout.WEST);
        controles.add(navegacion, BorderLayout.EAST);
        arriba.add(controles, BorderLayout.NORTH);

        JPanel tarjetas = new JPanel(new GridLayout(1, 2, 14, 0));
        tarjetas.setOpaque(false);
        tarjetas.add(tarjetaResultado("Producto más vendido", etiquetaMas, etiquetaMasDet));
        tarjetas.add(tarjetaResultado("Producto menos vendido", etiquetaMenos, etiquetaMenosDet));
        arriba.add(tarjetas, BorderLayout.CENTER);
        panel.add(arriba, BorderLayout.NORTH);

        JPanel grafico = tarjeta(new BorderLayout(0, 8));
        grafico.add(etiqueta("Ventas por producto (en dinero)", 16, true, TEXTO), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(panelBarras);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        grafico.add(scroll, BorderLayout.CENTER);
        panel.add(grafico, BorderLayout.CENTER);
        reconstruirSelector();
        return panel;
    }

    private JPanel tarjetaResultado(String titulo, JLabel nombre, JLabel detalle) {
        JPanel t = tarjeta(new BorderLayout(0, 4));
        t.add(etiqueta(titulo, 15, false, GRIS), BorderLayout.NORTH);
        t.add(nombre, BorderLayout.CENTER);
        t.add(detalle, BorderLayout.SOUTH);
        return t;
    }

    private void reconstruirSelector() {
        selectorPeriodo.removeAll();
        String[] nombres = {"Semana", "Mes", "Año"};
        for (int i = 0; i < nombres.length; i++) {
            final int indice = i;
            JButton b = boton(nombres[i], i == periodo ? AZUL : GRIS_BTN);
            b.addActionListener(e -> {
                periodo = indice;
                desplazamiento = 0;
                reconstruirSelector();
                actualizarGrafico();
            });
            selectorPeriodo.add(b);
        }
        selectorPeriodo.revalidate();
        selectorPeriodo.repaint();
    }

    private void actualizarGrafico() {
        LocalDate hoy = LocalDate.now();
        LocalDate ini;
        LocalDate fin;
        if (periodo == 0) {
            ini = hoy.with(DayOfWeek.MONDAY).plusWeeks(desplazamiento);
            fin = ini.plusDays(6);
        } else if (periodo == 1) {
            ini = hoy.withDayOfMonth(1).plusMonths(desplazamiento);
            fin = ini.withDayOfMonth(ini.lengthOfMonth());
        } else {
            ini = hoy.withDayOfYear(1).plusYears(desplazamiento);
            fin = ini.withDayOfYear(ini.lengthOfYear());
        }
        etiquetaRango.setText(ini.format(FORMATO_DIA) + "  –  " + fin.format(FORMATO_DIA));

        Map<Long, BigDecimal> montos = new LinkedHashMap<>();
        Map<Long, BigDecimal> cantidades = new LinkedHashMap<>();
        for (Producto p : inventario.getProductos()) {
            montos.put(p.getId(), BigDecimal.ZERO);
            cantidades.put(p.getId(), BigDecimal.ZERO);
        }
        for (Movimiento m : inventario.ventasEntre(
                ini.atStartOfDay().minusNanos(1), fin.atTime(LocalTime.MAX))) {
            if (montos.containsKey(m.getProductoId())) {
                montos.merge(m.getProductoId(), m.getTotal(), BigDecimal::add);
                cantidades.merge(m.getProductoId(), m.getCantidad(), BigDecimal::add);
            }
        }
        List<Barra> lista = new ArrayList<>();
        for (Producto p : inventario.getProductos()) {
            BigDecimal monto = montos.get(p.getId());
            lista.add(new Barra(p.getNombre(), monto, monto.signum() == 0 ? "Sin ventas"
                    : moneda.format(monto) + " · " + p.getUnidad().formato(cantidades.get(p.getId()))));
        }
        lista.sort((a, b) -> {
            int c = b.monto.compareTo(a.monto);
            return c != 0 ? c : a.nombre.compareToIgnoreCase(b.nombre);
        });
        panelBarras.setBarras(lista);

        etiquetaMas.setText("—");
        etiquetaMasDet.setText("Aún no hay productos.");
        etiquetaMenos.setText("—");
        etiquetaMenosDet.setText(" ");
        if (lista.isEmpty()) return;
        Barra top = lista.get(0);
        if (top.monto.signum() == 0) {
            etiquetaMasDet.setText("Todavía no hay ventas en este periodo.");
        } else {
            etiquetaMas.setText(top.nombre);
            etiquetaMasDet.setText(top.valor);
        }
        if (lista.size() > 1) {
            Barra bajo = lista.get(lista.size() - 1);
            int sinVentas = 0;
            for (Barra b : lista) if (b.monto.signum() == 0) sinVentas++;
            etiquetaMenos.setText(bajo.nombre);
            etiquetaMenosDet.setText(bajo.monto.signum() == 0
                    ? "Sin ventas · " + sinVentas + " producto(s) sin movimiento, ¿vale la pena conservarlos?"
                    : bajo.valor);
        }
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
        return filasProductos.get(tabla.convertRowIndexToModel(fila));
    }

    private void agregarAlCarrito() {
        Producto p = productoDe(tablaVenta);
        if (p == null) return;
        BigDecimal enCarrito = carrito.getOrDefault(p.getId(), BigDecimal.ZERO);
        BigDecimal disponible = p.getExistencias().subtract(enCarrito);
        if (disponible.signum() <= 0) {
            mostrarError("No hay más existencias de " + p.getNombre() + " para agregar.");
            return;
        }
        BigDecimal cantidad = pedirCantidad(p, disponible);
        if (cantidad == null) return;
        carrito.put(p.getId(), enCarrito.add(cantidad));
        actualizarCarrito();
        campoBusqueda.requestFocusInWindow();
        campoBusqueda.selectAll();
    }

    /** Ventana para elegir cuánto se vende: piezas o kilos (admite 1/2, 1/4, 0.5...). */
    private BigDecimal pedirCantidad(Producto p, BigDecimal disponible) {
        boolean kilo = p.getUnidad() == Producto.Unidad.KILOGRAMO;
        JDialog d = new JDialog(this, "Agregar al carrito", true);
        JPanel c = new JPanel();
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBackground(Color.WHITE);
        c.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        c.add(izquierda(etiqueta(p.getNombre(), 22, true, TEXTO)));
        c.add(izquierda(etiqueta(moneda.format(p.getPrecioVenta()) + (kilo ? " por kilo" : " por pieza")
                + "   ·   Disponible: " + p.getUnidad().formato(disponible), 14, false, GRIS)));
        c.add(Box.createVerticalStrut(16));
        c.add(izquierda(etiqueta(kilo ? "¿Cuántos kilos vas a vender?" : "¿Cuántas piezas vas a vender?",
                16, true, TEXTO)));
        c.add(Box.createVerticalStrut(6));
        JTextField cantidad = campo();
        cantidad.setText("1");
        c.add(cantidad);
        c.add(Box.createVerticalStrut(10));

        JPanel rapidos = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        rapidos.setOpaque(false);
        String[][] opciones = kilo
                ? new String[][] {{"¼ kg", "0.25"}, {"½ kg", "0.5"}, {"¾ kg", "0.75"}, {"1 kg", "1"}, {"2 kg", "2"}}
                : new String[][] {{"1", "1"}, {"2", "2"}, {"3", "3"}, {"5", "5"}, {"10", "10"}};
        for (String[] o : opciones) {
            JButton b = boton(o[0], MORADO);
            b.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
            b.addActionListener(e -> cantidad.setText(o[1]));
            rapidos.add(b);
        }
        c.add(rapidos);
        c.add(Box.createVerticalStrut(14));
        JLabel subtotal = etiqueta(" ", 20, true, VERDE);
        c.add(izquierda(subtotal));
        cantidad.getDocument().addDocumentListener(simple(() -> {
            try {
                BigDecimal q = leerCantidad(cantidad.getText(), p.getUnidad(), false);
                subtotal.setText("Subtotal: " + moneda.format(
                        p.getPrecioVenta().multiply(q).setScale(2, RoundingMode.HALF_UP)));
            } catch (IllegalArgumentException ex) {
                subtotal.setText(" ");
            }
        }));
        cantidad.setText("1");
        c.add(Box.createVerticalStrut(10));

        BigDecimal[] resultado = new BigDecimal[1];
        JButton ok = boton("Agregar", VERDE);
        JButton cancelar = boton("Cancelar", GRIS_BTN);
        Runnable aceptar = () -> {
            try {
                BigDecimal q = leerCantidad(cantidad.getText(), p.getUnidad(), false);
                if (q.compareTo(disponible) > 0) {
                    throw new IllegalArgumentException(
                            "Solo hay " + p.getUnidad().formato(disponible) + " disponibles.");
                }
                resultado[0] = q;
                d.dispose();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(d, ex.getMessage(), "Revisa la cantidad",
                        JOptionPane.ERROR_MESSAGE);
            }
        };
        ok.addActionListener(e -> aceptar.run());
        cantidad.addActionListener(e -> aceptar.run());
        cancelar.addActionListener(e -> d.dispose());
        JPanel botones = new JPanel(new GridLayout(1, 2, 10, 0));
        botones.setOpaque(false);
        botones.add(cancelar);
        botones.add(ok);
        c.add(botones);

        d.setContentPane(c);
        d.getRootPane().setDefaultButton(ok);
        d.pack();
        d.setMinimumSize(new Dimension(440, d.getHeight()));
        d.setLocationRelativeTo(this);
        cantidad.selectAll();
        d.setVisible(true);
        return resultado[0];
    }

    /** Acepta números, comas y fracciones como 1/2 o 1/4. */
    private BigDecimal leerCantidad(String texto, Producto.Unidad unidad, boolean permitirCero) {
        BigDecimal v;
        try {
            String t = texto.trim().replace(',', '.');
            if (t.contains("/")) {
                String[] partes = t.split("/");
                if (partes.length != 2) throw new NumberFormatException();
                v = new BigDecimal(partes[0].trim()).divide(
                        new BigDecimal(partes[1].trim()), 3, RoundingMode.HALF_UP);
            } else {
                v = new BigDecimal(t);
            }
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException(unidad == Producto.Unidad.PIEZA
                    ? "Escribe un número entero de piezas, por ejemplo 2."
                    : "Escribe los kilos, por ejemplo 0.5, 1/4 o 1.5.");
        }
        v = unidad.normalizar(v);
        if (v.signum() < 0 || (!permitirCero && v.signum() == 0)) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        return v;
    }

    private void quitarDelCarrito() {
        int fila = tablaCarrito.getSelectedRow();
        if (fila < 0) {
            mostrarError("Selecciona un artículo del carrito.");
            return;
        }
        carrito.remove(idsCarrito.get(fila));
        actualizarCarrito();
    }

    private BigDecimal importeLinea(Producto p, BigDecimal cantidad) {
        return p.getPrecioVenta().multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal totalCarrito() {
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> e : carrito.entrySet()) {
            Producto p = buscarProducto(e.getKey());
            if (p != null) total = total.add(importeLinea(p, e.getValue()));
        }
        return total;
    }

    private void actualizarCarrito() {
        modeloCarrito.setRowCount(0);
        idsCarrito.clear();
        for (Map.Entry<Long, BigDecimal> e : carrito.entrySet()) {
            Producto p = buscarProducto(e.getKey());
            if (p == null) continue;
            idsCarrito.add(p.getId());
            modeloCarrito.addRow(new Object[] {p.getNombre(), p.getUnidad().formato(e.getValue()),
                moneda.format(p.getPrecioVenta()), moneda.format(importeLinea(p, e.getValue()))});
        }
        actualizarTotales();
    }

    private void actualizarTotales() {
        BigDecimal total = totalCarrito();
        etiquetaTotal.setText(moneda.format(total));
        etiquetaCambio.setText(" ");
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
        BigDecimal total = totalCarrito();
        BigDecimal cambio = BigDecimal.ZERO;
        if (comboPago.getSelectedIndex() == 0) {
            try {
                BigDecimal recibido = leerDinero(campoRecibido.getText(), "monto recibido");
                if (recibido.compareTo(total) < 0) {
                    mostrarError("El monto recibido es menor al total.");
                    return;
                }
                cambio = recibido.subtract(total);
            } catch (IllegalArgumentException ex) {
                mostrarError(ex.getMessage());
                return;
            }
        }
        for (Map.Entry<Long, BigDecimal> e : carrito.entrySet()) {
            Producto p = buscarProducto(e.getKey());
            if (p == null || e.getValue().compareTo(p.getExistencias()) > 0) {
                mostrarError("Las existencias cambiaron. Revisa el carrito.");
                return;
            }
        }
        List<String> bajos = new ArrayList<>();
        try {
            for (Map.Entry<Long, BigDecimal> e : new ArrayList<>(carrito.entrySet())) {
                inventario.registrarVenta(e.getKey(), e.getValue());
                carrito.remove(e.getKey());
                Producto p = buscarProducto(e.getKey());
                if (p != null && p.getExistencias().compareTo(p.getUmbralAviso()) <= 0) {
                    bajos.add(p.getNombre() + " (" + p.getUnidad().formato(p.getExistencias()) + ")");
                }
            }
        } catch (IllegalArgumentException | java.io.IOException ex) {
            actualizarVista();
            mostrarError("La venta quedó incompleta: " + ex.getMessage());
            return;
        }
        String msg = "Total cobrado: " + moneda.format(total) + "\nMedio de pago: " + comboPago.getSelectedItem();
        if (comboPago.getSelectedIndex() == 0) msg += "\nCambio: " + moneda.format(cambio);
        if (!bajos.isEmpty()) msg += "\n\nSe está acabando: " + String.join(", ", bajos);
        campoRecibido.setText("");
        actualizarVista();
        JOptionPane.showMessageDialog(this, msg, "Venta registrada", JOptionPane.INFORMATION_MESSAGE);
    }

    private void filtrar() {
        String t = campoBusqueda.getText().trim();
        filtroVenta.setRowFilter(t.isEmpty() ? null
                : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(t), 1));
    }

    // ---------- inventario ----------

    private void dialogoProducto(Producto original) {
        boolean nuevo = original == null;
        JTextField nombre = campo();
        JTextField precio = campo();
        JTextField existencias = campo();
        JTextField umbral = campo();
        JComboBox<String> unidad = new JComboBox<>(new String[] {"Pieza", "Kilogramo"});
        unidad.setFont(fuente(Font.PLAIN, 15));
        JLabel lblPrecio = etiqueta(" ", 15, true, TEXTO);
        JLabel lblExistencias = etiqueta(" ", 15, true, TEXTO);
        JLabel lblUmbral = etiqueta(" ", 15, true, TEXTO);
        Runnable ajustar = () -> {
            boolean kilo = unidad.getSelectedIndex() == 1;
            lblPrecio.setText(kilo ? "Precio de venta por kilo:" : "Precio de venta por pieza:");
            lblExistencias.setText(kilo ? "¿Cuántos kilos tienes de este producto?"
                    : "¿Cuántas piezas tienes de este producto?");
            lblUmbral.setText(kilo ? "Avisar cuando queden (kilos):" : "Avisar cuando queden (piezas):");
        };
        if (nuevo) {
            umbral.setText("5");
        } else {
            nombre.setText(original.getNombre());
            unidad.setSelectedIndex(original.getUnidad().ordinal());
            precio.setText(original.getPrecioVenta().toPlainString());
            existencias.setText(original.getExistencias().stripTrailingZeros().toPlainString());
            umbral.setText(original.getUmbralAviso().stripTrailingZeros().toPlainString());
        }
        unidad.addActionListener(e -> ajustar.run());
        ajustar.run();
        Object[] campos = {
            etiqueta("Nombre del producto:", 15, true, TEXTO), nombre,
            etiqueta("¿Cómo se vende?", 15, true, TEXTO), unidad,
            lblPrecio, precio,
            lblExistencias, existencias,
            lblUmbral, umbral};
        if (JOptionPane.showConfirmDialog(this, campos, nuevo ? "Agregar producto" : "Editar producto",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            Producto.Unidad u = Producto.Unidad.values()[unidad.getSelectedIndex()];
            BigDecimal pr = leerDinero(precio.getText(), "precio de venta");
            BigDecimal ex = leerCantidad(existencias.getText(), u, true);
            BigDecimal um = leerCantidad(umbral.getText(), u, true);
            if (nuevo) {
                inventario.agregarProducto(nombre.getText().trim(), u, pr, ex, um);
            } else {
                inventario.editarProducto(original.getId(), nombre.getText().trim(), u, pr, ex, um);
            }
            actualizarVista();
        } catch (IllegalArgumentException | java.io.IOException exc) {
            mostrarError(exc.getMessage());
        }
    }

    private void eliminarProducto() {
        Producto p = productoDe(tablaInventario);
        if (p == null) return;
        if (JOptionPane.showConfirmDialog(this,
                "¿Eliminar \"" + p.getNombre() + "\" del inventario?\nLas ventas ya registradas se conservan.",
                "Eliminar producto", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION) return;
        try {
            inventario.eliminarProducto(p.getId());
            actualizarVista();
        } catch (IllegalArgumentException | java.io.IOException ex) {
            mostrarError(ex.getMessage());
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
        filasProductos = new ArrayList<>(inventario.getProductos());
        modeloProductos.setRowCount(0);
        StringBuilder avisos = new StringBuilder();
        for (Producto p : filasProductos) {
            modeloProductos.addRow(new Object[] {p.getId(), p.getNombre(),
                moneda.format(p.getPrecioVenta()) + (p.getUnidad() == Producto.Unidad.KILOGRAMO ? " / kg" : " / pza"),
                p.getUnidad().formato(p.getExistencias()), p.getUnidad().formato(p.getUmbralAviso())});
            if (p.getExistencias().compareTo(p.getUmbralAviso()) <= 0) {
                if (avisos.length() > 0) avisos.append("   |   ");
                avisos.append(p.getNombre()).append(" (").append(p.getUnidad().formato(p.getExistencias())).append(")");
            }
        }
        if (avisos.length() == 0) {
            etiquetaAvisos.setText("Sin avisos de stock bajo.");
            etiquetaAvisos.setForeground(VERDE);
        } else {
            etiquetaAvisos.setText("Se está acabando: " + avisos);
            etiquetaAvisos.setForeground(ROJO);
        }

        for (Iterator<Map.Entry<Long, BigDecimal>> it = carrito.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Long, BigDecimal> e = it.next();
            Producto p = buscarProducto(e.getKey());
            if (p == null || p.getExistencias().signum() == 0) it.remove();
            else if (e.getValue().compareTo(p.getExistencias()) > 0) e.setValue(p.getExistencias());
        }
        actualizarCarrito();

        llenarVentas(modeloDia, inventario.ventasAbiertas());
        actualizarCaja();

        filasCierres = new ArrayList<>(inventario.getCierres());
        modeloCierres.setRowCount(0);
        for (CierreCaja c : filasCierres) {
            modeloCierres.addRow(new Object[] {c.getFecha().format(FORMATO_DIA), c.getFecha().format(FORMATO_HORA),
                moneda.format(c.getTotalVentas()), moneda.format(c.getCuentaExtra()), moneda.format(c.getNeto())});
        }
        actualizarGrafico();
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "No se pudo completar la operación",
                JOptionPane.ERROR_MESSAGE);
    }
}