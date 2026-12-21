import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/*
 * Mini Paint en Java (POO)
 * Estructura: PaintApp (ventana) · Sidebar (panel izquierdo) · CanvasView (lienzo)
 *             Document (modelo + historial) · AppState (estado observable)
 *             Tool / Tools (herramientas como estrategias)
 */

/** Contrato de una herramienta de dibujo (patrón Strategy). */
interface Tool {
    /** Nombre que se muestra en la interfaz. */
    String name();

    /** El usuario presionó el mouse sobre el lienzo. */
    void press(Point p);

    /** El usuario arrastra el mouse con el botón presionado. */
    default void drag(Point p) {}

    /** El usuario soltó el botón del mouse. */
    default void release(Point p) {}

    /** Dibuja la vista previa de lo que se está creando, sin tocar la imagen. */
    default void preview(Graphics2D g) {}
}

/** Estado observable: herramienta activa, color, grosor y relleno. */
class AppState {
    static final String TOOL = "tool";
    static final String COLOR = "color";
    static final String WIDTH = "width";
    static final String FILL = "fill";

    private final PropertyChangeSupport events = new PropertyChangeSupport(this);
    private Tool tool;
    private Color color = Color.BLACK;
    private int width = 6;
    private boolean fill;

    void addListener(PropertyChangeListener listener) {
        events.addPropertyChangeListener(listener);
    }

    Tool getTool() { return tool; }

    void setTool(Tool newTool) {
        Tool old = tool;
        tool = newTool;
        events.firePropertyChange(TOOL, old, newTool);
    }

    Color getColor() { return color; }

    void setColor(Color newColor) {
        Color old = color;
        color = newColor;
        events.firePropertyChange(COLOR, old, newColor);
    }

    int getWidth() { return width; }

    void setWidth(int newWidth) {
        int old = width;
        width = newWidth;
        events.firePropertyChange(WIDTH, old, newWidth);
    }

    boolean isFill() { return fill; }

    void setFill(boolean newFill) {
        boolean old = fill;
        fill = newFill;
        events.firePropertyChange(FILL, old, newFill);
    }
}

/**
 * Modelo del dibujo: imagen actual, historial de deshacer/rehacer y archivos.
 * Cada trazo va entre beginStroke() y endStroke(); solo entra al historial si la imagen cambió.
 */
class Document {
    static final String IMAGE = "image";
    private static final int HISTORY_LIMIT = 40;

    private final PropertyChangeSupport events = new PropertyChangeSupport(this);
    private final Deque<BufferedImage> undoStack = new ArrayDeque<>();
    private final Deque<BufferedImage> redoStack = new ArrayDeque<>();
    private BufferedImage image;
    private BufferedImage strokeStart;

    Document(int width, int height) {
        image = blank(width, height);
    }

    BufferedImage getImage() { return image; }

    void addListener(PropertyChangeListener listener) {
        events.addPropertyChangeListener(listener);
    }

    boolean canUndo() { return !undoStack.isEmpty(); }
    boolean canRedo() { return !redoStack.isEmpty(); }

    /** Al presionar el mouse: guarda una copia para poder deshacer el trazo. */
    void beginStroke() {
        strokeStart = copy(image);
    }

    /** Al soltar el mouse: registra el trazo si la imagen cambió. */
    void endStroke() {
        if (strokeStart != null && !Arrays.equals(pixels(strokeStart), pixels(image))) {
            undoStack.push(strokeStart);
            if (undoStack.size() > HISTORY_LIMIT) {
                undoStack.removeLast();
            }
            redoStack.clear();
        }
        strokeStart = null;
        changed();
    }

    /** Avisa a las vistas que la imagen cambió. */
    void changed() {
        events.firePropertyChange(IMAGE, null, image);
    }

    void undo() {
        if (!canUndo()) return;
        redoStack.push(copy(image));
        image = undoStack.pop();
        changed();
    }

    void redo() {
        if (!canRedo()) return;
        undoStack.push(copy(image));
        image = redoStack.pop();
        changed();
    }

    /** Reemplaza la imagen completa; el cambio también es deshacible. */
    void replaceImage(BufferedImage nueva) {
        beginStroke();
        image = nueva;
        endStroke();
    }

    void clear() {
        replaceImage(blank(image.getWidth(), image.getHeight()));
    }

    void newCanvas(int width, int height) {
        replaceImage(blank(width, height));
    }

    void open(File file) throws IOException {
        BufferedImage src = ImageIO.read(file);
        if (src == null) {
            throw new IOException("formato no compatible");
        }
        BufferedImage img = blank(src.getWidth(), src.getHeight());
        Graphics2D g = img.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        replaceImage(img);
    }

    void save(File file) throws IOException {
        if (!ImageIO.write(image, "png", file)) {
            throw new IOException("no se pudo escribir el PNG");
        }
    }

    /** Acceso directo a los píxeles ARGB; las herramientas lo usan para ir rápido. */
    static int[] pixels(BufferedImage img) {
        return ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
    }

    private static BufferedImage blank(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return img;
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage c = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int[] from = pixels(src);
        System.arraycopy(from, 0, pixels(c), 0, from.length);
        return c;
    }
}

/** Catálogo de herramientas. Cada clase interna es una estrategia distinta de dibujo. */
final class Tools {
    private Tools() {}

    static List<Tool> create(AppState state, Document doc) {
        return List.of(
                new Freehand(state, doc, "Lápiz", state::getColor),
                new Freehand(state, doc, "Goma", () -> Color.WHITE),
                new LineTool(state, doc),
                new RectTool(state, doc),
                new OvalTool(state, doc),
                new Fill(state, doc),
                new Picker(state, doc));
    }

    /** Base común: acceso al estado y configuración del trazo. */
    private abstract static class Base implements Tool {
        protected final AppState state;
        protected final Document doc;

        Base(AppState state, Document doc) {
            this.state = state;
            this.doc = doc;
        }

        protected void style(Graphics2D g) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(state.getWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }

        protected Graphics2D onImage() {
            Graphics2D g = doc.getImage().createGraphics();
            style(g);
            return g;
        }
    }

    /** Trazo libre. Sirve como lápiz o como goma según el color que reciba. */
    private static final class Freehand extends Base {
        private final String label;
        private final Supplier<Color> color;
        private Point last;

        Freehand(AppState state, Document doc, String label, Supplier<Color> color) {
            super(state, doc);
            this.label = label;
            this.color = color;
        }

        @Override public String name() { return label; }

        @Override public void press(Point p) {
            doc.beginStroke();
            last = p;
            segment(p, p);
        }

        @Override public void drag(Point p) {
            segment(last, p);
            last = p;
        }

        @Override public void release(Point p) {
            doc.endStroke();
            last = null;
        }

        private void segment(Point a, Point b) {
            Graphics2D g = onImage();
            g.setColor(color.get());
            g.drawLine(a.x, a.y, b.x, b.y);
            g.dispose();
            doc.changed();
        }
    }

    /** Base para figuras: vista previa mientras se arrastra y dibujo final al soltar. */
    private abstract static class ShapeTool extends Base {
        private Point start, end;

        ShapeTool(AppState state, Document doc) {
            super(state, doc);
        }

        protected abstract Shape shape(Point a, Point b);

        protected boolean fillable() { return false; }

        protected static Rectangle2D box(Point a, Point b) {
            return new Rectangle2D.Double(
                    Math.min(a.x, b.x), Math.min(a.y, b.y),
                    Math.abs(a.x - b.x), Math.abs(a.y - b.y));
        }

        @Override public void press(Point p) {
            doc.beginStroke();
            start = end = p;
        }

        @Override public void drag(Point p) {
            end = p;
        }

        @Override public void release(Point p) {
            end = p;
            Graphics2D g = onImage();
            paint(g);
            g.dispose();
            start = null;
            doc.endStroke();
        }

        @Override public void preview(Graphics2D g) {
            if (start != null) {
                style(g);
                paint(g);
            }
        }

        private void paint(Graphics2D g) {
            g.setColor(state.getColor());
            Shape s = shape(start, end);
            if (fillable() && state.isFill()) {
                g.fill(s);
            } else {
                g.draw(s);
            }
        }
    }

    private static final class LineTool extends ShapeTool {
        LineTool(AppState state, Document doc) { super(state, doc); }
        @Override public String name() { return "Línea"; }
        @Override protected Shape shape(Point a, Point b) {
            return new Line2D.Double(a.x, a.y, b.x, b.y);
        }
    }

    private static final class RectTool extends ShapeTool {
        RectTool(AppState state, Document doc) { super(state, doc); }
        @Override public String name() { return "Rectángulo"; }
        @Override protected boolean fillable() { return true; }
        @Override protected Shape shape(Point a, Point b) { return box(a, b); }
    }

    private static final class OvalTool extends ShapeTool {
        OvalTool(AppState state, Document doc) { super(state, doc); }
        @Override public String name() { return "Óvalo"; }
        @Override protected boolean fillable() { return true; }
        @Override protected Shape shape(Point a, Point b) {
            Ellipse2D e = new Ellipse2D.Double();
            e.setFrame(box(a, b));
            return e;
        }
    }

    /** Relleno por inundación con pila explícita (sin recursión). */
    private static final class Fill extends Base {
        Fill(AppState state, Document doc) { super(state, doc); }

        @Override public String name() { return "Relleno"; }

        @Override public void press(Point p) {
            BufferedImage img = doc.getImage();
            doc.beginStroke();
            floodFill(Document.pixels(img), img.getWidth(), img.getHeight(),
                    p.x, p.y, state.getColor().getRGB());
            doc.endStroke();
        }

        private static void floodFill(int[] px, int w, int h, int x, int y, int newRgb) {
            int start = y * w + x;
            int target = px[start];
            if (target == newRgb) return;

            int[] stack = new int[w * h];
            int sp = 0;
            px[start] = newRgb;
            stack[sp++] = start;

            while (sp > 0) {
                int i = stack[--sp];
                int cx = i % w, cy = i / w;
                if (cx > 0)     sp = fillIfMatch(px, stack, sp, i - 1, target, newRgb);
                if (cx < w - 1) sp = fillIfMatch(px, stack, sp, i + 1, target, newRgb);
                if (cy > 0)     sp = fillIfMatch(px, stack, sp, i - w, target, newRgb);
                if (cy < h - 1) sp = fillIfMatch(px, stack, sp, i + w, target, newRgb);
            }
        }

        private static int fillIfMatch(int[] px, int[] stack, int sp, int i, int target, int newRgb) {
            if (px[i] != target) return sp;
            px[i] = newRgb;
            stack[sp] = i;
            return sp + 1;
        }
    }

    /** Gotero: toma el color del píxel donde se hace clic. */
    private static final class Picker extends Base {
        Picker(AppState state, Document doc) { super(state, doc); }

        @Override public String name() { return "Gotero"; }

        @Override public void press(Point p) {
            state.setColor(new Color(doc.getImage().getRGB(p.x, p.y)));
        }
    }
}

/** Vista del lienzo: zoom (Ctrl + rueda), vista previa y reenvío del mouse a la herramienta activa. */
class CanvasView extends JPanel {
    private static final int MARGIN = 24;
    private static final double MIN_ZOOM = 0.25, MAX_ZOOM = 8.0;

    private final Document doc;
    private final AppState state;
    private final Consumer<String> status;
    private double zoom = 1.0;
    private boolean painting;
    private Dimension lastSize;

    CanvasView(Document doc, AppState state, Consumer<String> status) {
        this.doc = doc;
        this.state = state;
        this.status = status;
        setBackground(new Color(70, 72, 76));
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

        doc.addListener(e -> {
            Dimension d = getPreferredSize();
            if (!d.equals(lastSize)) {
                lastSize = d;
                revalidate();
            }
            repaint();
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1 && imageBounds().contains(e.getPoint())) {
                    painting = true;
                    state.getTool().press(toImage(e.getPoint()));
                    repaint();
                }
            }

            @Override public void mouseDragged(MouseEvent e) {
                if (painting) {
                    state.getTool().drag(toImage(e.getPoint()));
                    repaint();
                }
                showPosition(e.getPoint());
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (painting) {
                    painting = false;
                    state.getTool().release(toImage(e.getPoint()));
                    repaint();
                }
            }

            @Override public void mouseMoved(MouseEvent e) {
                showPosition(e.getPoint());
            }

            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                if (e.isControlDown()) {
                    zoomBy(e.getWheelRotation() < 0 ? 1.1 : 1 / 1.1);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    double getZoom() { return zoom; }

    void setZoom(double newZoom) {
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newZoom));
        revalidate();
        repaint();
    }

    void zoomBy(double factor) {
        setZoom(zoom * factor);
    }

    @Override public Dimension getPreferredSize() {
        BufferedImage img = doc.getImage();
        return new Dimension(
                (int) (img.getWidth() * zoom) + 2 * MARGIN,
                (int) (img.getHeight() * zoom) + 2 * MARGIN);
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        Rectangle r = imageBounds();

        g2.setColor(new Color(0, 0, 0, 110));
        g2.fillRect(r.x + 6, r.y + 6, r.width, r.height);

        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(doc.getImage(), r.x, r.y, r.width, r.height, null);

        g2.translate(r.x, r.y);
        g2.scale(zoom, zoom);
        state.getTool().preview(g2);
        g2.dispose();
    }

    /** Rectángulo donde se dibuja la imagen: centrada si hay espacio, con margen si no. */
    private Rectangle imageBounds() {
        BufferedImage img = doc.getImage();
        int w = (int) (img.getWidth() * zoom);
        int h = (int) (img.getHeight() * zoom);
        return new Rectangle(
                Math.max(MARGIN, (getWidth() - w) / 2),
                Math.max(MARGIN, (getHeight() - h) / 2),
                w, h);
    }

    private Point toImage(Point p) {
        Rectangle r = imageBounds();
        BufferedImage img = doc.getImage();
        int x = clamp((int) Math.floor((p.x - r.x) / zoom), img.getWidth() - 1);
        int y = clamp((int) Math.floor((p.y - r.y) / zoom), img.getHeight() - 1);
        return new Point(x, y);
    }

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(value, max));
    }

    private void showPosition(Point p) {
        int percent = (int) Math.round(zoom * 100);
        if (imageBounds().contains(p)) {
            Point ip = toImage(p);
            status.accept(String.format("x: %d, y: %d   |   zoom %d%%", ip.x, ip.y, percent));
        } else {
            status.accept(String.format("zoom %d%%", percent));
        }
    }
}

/** Panel izquierdo: herramientas, grosor, relleno, colores, guardado y créditos. */
class Sidebar extends JPanel {
    private static final Color[] PALETTE = {
            Color.BLACK, Color.WHITE, Color.RED, new Color(255, 140, 0),
            Color.YELLOW, new Color(46, 125, 50), Color.CYAN, Color.BLUE,
            new Color(123, 31, 162), Color.PINK, new Color(121, 85, 72), Color.GRAY
    };
    private static final String[] SIZE_LABELS = {"Fina (2)", "Media (6)", "Gruesa (12)", "Extra (22)"};
    private static final int[] SIZES = {2, 6, 12, 22};

    private final Map<Tool, JToggleButton> toolButtons = new HashMap<>();
    private final ColorBox current;

    Sidebar(AppState state, List<Tool> tools, Runnable onSave) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setPreferredSize(new Dimension(190, 0));

        // Herramientas
        JPanel toolGrid = titled("Herramientas", new GridLayout(0, 2, 4, 4));
        ButtonGroup group = new ButtonGroup();
        for (Tool t : tools) {
            JToggleButton b = new JToggleButton(t.name());
            b.addActionListener(e -> state.setTool(t));
            group.add(b);
            toolButtons.put(t, b);
            toolGrid.add(b);
        }
        toolButtons.get(state.getTool()).setSelected(true);

        // Grosor: cuatro tamaños de pluma
        JPanel grosor = titled("Grosor", new GridLayout(0, 2, 4, 4));
        ButtonGroup sizeGroup = new ButtonGroup();
        for (int i = 0; i < SIZES.length; i++) {
            int width = SIZES[i];
            JToggleButton b = new JToggleButton(SIZE_LABELS[i]);
            b.addActionListener(e -> state.setWidth(width));
            b.setSelected(width == state.getWidth());
            sizeGroup.add(b);
            grosor.add(b);
        }

        // Relleno
        JCheckBox fill = new JCheckBox("Rellenar figuras");
        fill.addActionListener(e -> state.setFill(fill.isSelected()));

        // Colores
        current = new ColorBox(state.getColor(), 170, 30);
        JPanel palette = titled("Colores", new GridLayout(0, 3, 6, 6));
        for (Color c : PALETTE) {
            ColorBox box = new ColorBox(c, 30, 30);
            box.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    state.setColor(c);
                }
            });
            palette.add(box);
        }
        JButton more = new JButton("Más colores...");
        more.addActionListener(e -> {
            Color chosen = JColorChooser.showDialog(this, "Elegir color", state.getColor());
            if (chosen != null) {
                state.setColor(chosen);
            }
        });

        // Guardar
        JButton save = new JButton("Guardar PNG");
        save.addActionListener(e -> onSave.run());

        // Créditos del desarrollo (visibles dentro de la ventana)
        JPanel credits = titled("Créditos", new BorderLayout());
        credits.add(new JLabel("<html><center>Adriano Fabio Rosales Lopez</center></html>"),
                BorderLayout.CENTER);

        state.addListener(e -> {
            switch (e.getPropertyName()) {
                case AppState.TOOL -> toolButtons.get((Tool) e.getNewValue()).setSelected(true);
                case AppState.COLOR -> current.setColor((Color) e.getNewValue());
                default -> { }
            }
        });

        for (JComponent part : List.of(toolGrid, grosor, fill, palette, current, more, save)) {
            part.setAlignmentX(LEFT_ALIGNMENT);
            part.setMaximumSize(new Dimension(Integer.MAX_VALUE, part.getPreferredSize().height));
            add(part);
            add(Box.createVerticalStrut(8));
        }
        add(Box.createVerticalGlue());
        credits.setAlignmentX(LEFT_ALIGNMENT);
        credits.setMaximumSize(new Dimension(Integer.MAX_VALUE, credits.getPreferredSize().height));
        add(credits);
    }

    private static JPanel titled(String title, LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(title),
                BorderFactory.createEmptyBorder(4, 4, 6, 4)));
        return p;
    }

    /** Cuadro de color cuadrado: sirve para la paleta y para mostrar el color actual. */
    private static final class ColorBox extends JComponent {
        private Color color;

        ColorBox(Color color, int width, int height) {
            this.color = color;
            setPreferredSize(new Dimension(width, height));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        Color getColor() { return color; }

        void setColor(Color c) {
            color = c;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            g.setColor(color);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Color.GRAY);
            g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
        }
    }
}

/** Ventana principal: arma la interfaz, menús, atajos y diálogos de archivo. */
public class PaintApp extends JFrame {
    private static final int CANVAS_W = 800, CANVAS_H = 520;
    private static final int MENU_KEY = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

    private static final String SHORTCUTS = """
            Ctrl + N          Nuevo lienzo
            Ctrl + O          Abrir imagen
            Ctrl + S          Guardar como PNG
            Ctrl + Z          Deshacer
            Ctrl + Y          Rehacer
            Ctrl + (+) / (-)  Acercar / alejar
            Ctrl + rueda      Zoom con el mouse
            """;

    private static final String CREDITS = """
            Créditos del desarrollo
            Proyecto: Paint en Java (POO)

            Integrantes del equipo:
            - Adriano Fabio Rosales Lopez
            """;

    private final AppState state = new AppState();
    private final Document doc = new Document(CANVAS_W, CANVAS_H);
    private final JLabel status = new JLabel(" ");
    private final JMenuItem undoItem = item("Deshacer", KeyEvent.VK_Z, e -> doc.undo());
    private final JMenuItem redoItem = item("Rehacer", KeyEvent.VK_Y, e -> doc.redo());
    private final CanvasView canvas;

    public PaintApp() {
        super("Mini Paint - POO Java");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(createIcon());

        canvas = new CanvasView(doc, state, status::setText);
        List<Tool> tools = Tools.create(state, doc);

        state.addListener(e -> {
            if (AppState.TOOL.equals(e.getPropertyName())) {
                setTitle("Mini Paint - " + ((Tool) e.getNewValue()).name());
            }
        });
        state.setTool(tools.get(0));

        doc.addListener(e -> {
            undoItem.setEnabled(doc.canUndo());
            redoItem.setEnabled(doc.canRedo());
        });

        setLayout(new BorderLayout());
        add(new Sidebar(state, tools, this::saveImage), BorderLayout.WEST);

        JScrollPane scroll = new JScrollPane(canvas);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        add(status, BorderLayout.SOUTH);

        setJMenuBar(buildMenuBar());
        undoItem.setEnabled(false);
        redoItem.setEnabled(false);

        setSize(1100, 780);
        setLocationRelativeTo(null);
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu archivo = new JMenu("Archivo");
        archivo.add(item("Nuevo", KeyEvent.VK_N, e -> newCanvas()));
        archivo.add(item("Abrir...", KeyEvent.VK_O, e -> openImage()));
        archivo.add(item("Guardar como PNG...", KeyEvent.VK_S, e -> saveImage()));
        archivo.addSeparator();
        archivo.add(item("Salir", 0, e -> System.exit(0)));

        JMenu editar = new JMenu("Editar");
        editar.add(undoItem);
        editar.add(redoItem);
        editar.addSeparator();
        editar.add(item("Limpiar lienzo", 0, e -> doc.clear()));

        JMenu ver = new JMenu("Ver");
        ver.add(item("Acercar", KeyEvent.VK_EQUALS, e -> canvas.zoomBy(1.25)));
        ver.add(item("Alejar", KeyEvent.VK_MINUS, e -> canvas.zoomBy(0.8)));
        ver.add(item("Tamaño real", KeyEvent.VK_0, e -> canvas.setZoom(1)));

        JMenu ayuda = new JMenu("Ayuda");
        ayuda.add(item("Atajos de teclado", 0, e -> info("Atajos de teclado", SHORTCUTS)));
        ayuda.add(item("Créditos", 0, e -> info("Créditos", CREDITS)));

        bar.add(archivo);
        bar.add(editar);
        bar.add(ver);
        bar.add(ayuda);
        return bar;
    }

    private static JMenuItem item(String text, int key, ActionListener action) {
        JMenuItem it = new JMenuItem(text);
        if (key != 0) {
            it.setAccelerator(KeyStroke.getKeyStroke(key, MENU_KEY));
        }
        it.addActionListener(action);
        return it;
    }

    private void newCanvas() {
        int r = JOptionPane.showConfirmDialog(this,
                "¿Empezar un lienzo nuevo? Podrás deshacerlo con Ctrl+Z.",
                "Nuevo lienzo", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            doc.newCanvas(CANVAS_W, CANVAS_H);
        }
    }

    private void openImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Imágenes (png, jpg)", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            doc.open(chooser.getSelectedFile());
        } catch (IOException ex) {
            error("No se pudo abrir la imagen: " + ex.getMessage());
        }
    }

    private void saveImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar dibujo");
        chooser.setFileFilter(new FileNameExtensionFilter("Imagen PNG (*.png)", "png"));
        chooser.setSelectedFile(new File("dibujo.png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getAbsolutePath() + ".png");
        }
        try {
            doc.save(file);
            info("Guardar", "Imagen guardada correctamente.");
        } catch (IOException ex) {
            error("Error al guardar la imagen: " + ex.getMessage());
        }
    }

    private void info(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /** Usa icono.png si existe; si no, genera uno como respaldo. */
    private static Image createIcon() {
        try {
            File file = new File("icono.png");
            if (file.exists()) {
                BufferedImage icon = ImageIO.read(file);
                if (icon != null) return icon;
            }
        } catch (IOException e) {
            System.err.println("No se pudo cargar el ícono: " + e.getMessage());
        }
        BufferedImage fallback = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = fallback.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(33, 150, 243));
        g.fillRoundRect(2, 2, 28, 28, 8, 8);
        g.setColor(Color.WHITE);
        g.fillOval(9, 9, 14, 14);
        g.dispose();
        return fallback;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Si falla, se usa el aspecto predeterminado de Java
            }
            new PaintApp().setVisible(true);
        });
    }
}
