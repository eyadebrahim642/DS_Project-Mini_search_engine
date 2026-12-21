import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Centralized retro terminal theme: palette, bundled/system font loading,
 * focusable 2px/3px borders, flat hover buttons, and custom dark scrollbars.
 */
public final class Theme {
    // Core retro palette (no white and no default Swing gray anywhere)
    public static final Color BG = new Color(0x14, 0x11, 0x0a);
    public static final Color PANEL_BG = new Color(0x1d, 0x19, 0x10);
    public static final Color ROW_HOVER = new Color(0x2a, 0x23, 0x15);
    public static final Color YELLOW = new Color(0xf7, 0xe3, 0x76);
    public static final Color DIM = new Color(0x7d, 0x70, 0x3b);
    public static final Color ACCENT = new Color(0xff, 0x7a, 0x29);
    public static final Color GREEN = new Color(0x28, 0xc8, 0x40);

    // Custom title-bar control dots
    public static final Color DOT_RED = new Color(0xff, 0x5f, 0x57);
    public static final Color DOT_YELLOW = new Color(0xfe, 0xbc, 0x2e);
    public static final Color DOT_GREEN = GREEN;

    // Loaded or fallback fonts
    public static final Font TITLE_FONT;
    public static final Font HEADING_FONT;
    public static final Font BODY_FONT;
    public static final Font BODY_BOLD_FONT;
    public static final Font BODY_LARGE_FONT;
    public static final Font SMALL_FONT;

    static {
        loadBundledFonts();
        String bodyFamily = pickFamily("Share Tech Mono", Font.MONOSPACED);
        String headingFamily = pickFamily("Orbitron", Font.SANS_SERIF);

        TITLE_FONT = new Font(headingFamily, Font.BOLD, 16);
        HEADING_FONT = new Font(headingFamily, Font.BOLD, 13);
        BODY_FONT = new Font(bodyFamily, Font.PLAIN, 14);
        BODY_BOLD_FONT = new Font(bodyFamily, Font.BOLD, 14);
        BODY_LARGE_FONT = new Font(bodyFamily, Font.PLAIN, 17);
        SMALL_FONT = new Font(bodyFamily, Font.PLAIN, 12);
    }

    private Theme() {
    }

    /**
     * Loads any .ttf files from ./fonts (or MiniSearchEngine/fonts) if present.
     */
    private static void loadBundledFonts() {
        File fontsDir = new File("fonts");
        if (!fontsDir.isDirectory()) {
            fontsDir = new File("MiniSearchEngine", "fonts");
        }
        if (!fontsDir.isDirectory()) {
            return;
        }
        File[] files = fontsDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".ttf"));
        if (files == null) {
            return;
        }
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (File fontFile : files) {
            try {
                Font loaded = Font.createFont(Font.TRUETYPE_FONT, fontFile);
                ge.registerFont(loaded);
            } catch (FontFormatException | IOException ignored) {
                // Fall back to installed or logical fonts if a font file cannot be read.
            }
        }
    }

    private static String pickFamily(String preferred, String fallback) {
        String[] families = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        Set<String> available = new HashSet<>();
        for (String family : families) {
            available.add(family.toLowerCase(Locale.ROOT));
        }
        return available.contains(preferred.toLowerCase(Locale.ROOT)) ? preferred : fallback;
    }

    public static Border windowBorder() {
        return BorderFactory.createLineBorder(YELLOW, 3);
    }

    public static Border panelBorder(boolean focused, int padX, int padY) {
        Border line = BorderFactory.createLineBorder(focused ? ACCENT : YELLOW, 2);
        if (padX <= 0 && padY <= 0) {
            return line;
        }
        return BorderFactory.createCompoundBorder(
                line,
                BorderFactory.createEmptyBorder(padY, padX, padY, padX)
        );
    }

    /**
     * Highlights a component's 2px border in orange when the focusTarget gains focus.
     */
    public static void bindFocusBorder(JComponent focusTarget, JComponent borderedComponent, int padX, int padY) {
        borderedComponent.setBorder(panelBorder(false, padX, padY));
        focusTarget.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                borderedComponent.setBorder(panelBorder(true, padX, padY));
            }

            @Override
            public void focusLost(FocusEvent e) {
                borderedComponent.setBorder(panelBorder(false, padX, padY));
            }
        });
    }

    public static void styleTextField(JTextField field) {
        field.setBackground(PANEL_BG);
        field.setForeground(YELLOW);
        field.setCaretColor(ACCENT);
        field.getCaret().setBlinkRate(500);
        field.setSelectionColor(ACCENT);
        field.setSelectedTextColor(BG);
        field.setFont(BODY_LARGE_FONT);
        field.setOpaque(true);
        bindFocusBorder(field, field, 10, 8);
    }

    public static void styleScrollPane(JScrollPane scrollPane, JComponent focusTarget) {
        scrollPane.setBackground(PANEL_BG);
        scrollPane.getViewport().setBackground(PANEL_BG);
        scrollPane.setOpaque(true);
        scrollPane.getViewport().setOpaque(true);

        scrollPane.getVerticalScrollBar().setUI(new RetroScrollBarUI());
        scrollPane.getHorizontalScrollBar().setUI(new RetroScrollBarUI());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(16);

        JPanel corner = new JPanel();
        corner.setBackground(BG);
        scrollPane.setCorner(ScrollPaneConstants.LOWER_RIGHT_CORNER, corner);

        if (focusTarget != null) {
            bindFocusBorder(focusTarget, scrollPane, 0, 0);
        } else {
            scrollPane.setBorder(panelBorder(false, 0, 0));
        }
    }

    /**
     * Flat retro button: yellow 2px border, orange fill on hover/press,
     * dimmed palette when disabled, and visible orange focus ring.
     */
    public static class RetroButton extends JButton {
        private boolean hovered = false;
        private boolean pressed = false;

        public RetroButton(String text) {
            super(text);
            setFont(HEADING_FONT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean enabled = isEnabled();
            boolean activeFill = enabled && (hovered || pressed);

            Color bg = !enabled ? BG : (activeFill ? ACCENT : PANEL_BG);
            Color border = !enabled ? DIM : (activeFill || isFocusOwner() ? ACCENT : YELLOW);
            Color fg = !enabled ? DIM : (activeFill ? BG : YELLOW);

            g2.setColor(bg);
            g2.fillRect(0, 0, w, h);

            g2.setColor(border);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(1, 1, w - 3, h - 3);

            // Inner focus ring when focused via keyboard
            if (enabled && isFocusOwner()) {
                g2.setColor(activeFill ? BG : ACCENT);
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        1f, new float[]{3f, 2f}, 0f));
                g2.drawRect(4, 4, w - 9, h - 9);
            }

            g2.setFont(getFont());
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), tx, ty);
            g2.dispose();
        }
    }

    /**
     * Custom dark scrollbar UI with zero default Swing gray.
     */
    private static class RetroScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            trackColor = BG;
            thumbColor = DIM;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            g.setColor(BG);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(isDragging || isThumbRollover() ? ACCENT : DIM);
            g2.fillRect(thumbBounds.x + 2, thumbBounds.y + 2,
                    Math.max(2, thumbBounds.width - 4), Math.max(2, thumbBounds.height - 4));
            g2.dispose();
        }
    }
}
