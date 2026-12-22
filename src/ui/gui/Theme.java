package ui.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;

/**
 * Readora Design System — Navy & Academic Gold palette with live Light / Dark mode switching.
 */
public final class Theme {

    // Light palette tokens (harmonized with Damanhur University navy & gold logo)
    private static final Color L_BG = new Color(0xF4, 0xF6, 0xFA);
    private static final Color L_SURFACE = Color.WHITE;
    private static final Color L_HEADER_BG = new Color(0xF8, 0xFA, 0xFD);
    private static final Color L_BORDER = new Color(0xE2, 0xE7, 0xF0);
    private static final Color L_PRIMARY = new Color(0x0B, 0x25, 0x45);
    private static final Color L_PRIMARY_HOVER = new Color(0x16, 0x3A, 0x68);
    private static final Color L_PRIMARY_LIGHT = new Color(0xE8, 0xEE, 0xF7);
    private static final Color L_ACCENT_GOLD = new Color(0xC8, 0x92, 0x1F);
    private static final Color L_INK = new Color(0x13, 0x22, 0x38);
    private static final Color L_MUTED = new Color(0x5E, 0x6C, 0x84);
    private static final Color L_NEUTRAL_BG = new Color(0xEE, 0xF2, 0xF7);
    private static final Color L_WARNING = new Color(0xB5, 0x47, 0x08);
    private static final Color L_WARNING_BG = new Color(0xFF, 0xF8, 0xE7);
    private static final Color L_WARNING_BORDER = new Color(0xF3, 0xD2, 0x7A);
    private static final Color L_DANGER = new Color(0xB4, 0x23, 0x18);
    private static final Color L_DANGER_HOVER = new Color(0x91, 0x20, 0x18);
    private static final Color L_DANGER_BG = new Color(0xFE, 0xF2, 0xF2);
    private static final Color L_SUCCESS = new Color(0x02, 0x7A, 0x48);
    private static final Color L_SUCCESS_BG = new Color(0xEC, 0xFD, 0xF3);

    // Dark palette tokens (midnight navy + warm gold accents)
    private static final Color D_BG = new Color(0x0B, 0x12, 0x20);
    private static final Color D_SURFACE = new Color(0x13, 0x1C, 0x2E);
    private static final Color D_HEADER_BG = new Color(0x19, 0x24, 0x3B);
    private static final Color D_BORDER = new Color(0x26, 0x34, 0x4F);
    private static final Color D_PRIMARY = new Color(0x3B, 0x82, 0xF6);
    private static final Color D_PRIMARY_HOVER = new Color(0x25, 0x63, 0xEB);
    private static final Color D_PRIMARY_LIGHT = new Color(0x1E, 0x32, 0x56);
    private static final Color D_ACCENT_GOLD = new Color(0xE2, 0xB0, 0x4A);
    private static final Color D_INK = new Color(0xE7, 0xEE, 0xF8);
    private static final Color D_MUTED = new Color(0x93, 0xA4, 0xBD);
    private static final Color D_NEUTRAL_BG = new Color(0x1B, 0x27, 0x40);
    private static final Color D_WARNING = new Color(0xF6, 0xC4, 0x53);
    private static final Color D_WARNING_BG = new Color(0x2F, 0x26, 0x12);
    private static final Color D_WARNING_BORDER = new Color(0x6E, 0x53, 0x1F);
    private static final Color D_DANGER = new Color(0xDC, 0x26, 0x26);
    private static final Color D_DANGER_HOVER = new Color(0xB9, 0x1C, 0x1C);
    private static final Color D_DANGER_BG = new Color(0x35, 0x1A, 0x1E);
    private static final Color D_SUCCESS = new Color(0x34, 0xD3, 0x99);
    private static final Color D_SUCCESS_BG = new Color(0x10, 0x2F, 0x27);

    // Active tokens (updated dynamically when switching Light / Dark mode)
    public static Color BG = L_BG;
    public static Color SURFACE = L_SURFACE;
    public static Color HEADER_BG = L_HEADER_BG;
    public static Color BORDER = L_BORDER;
    public static Color BORDER_FOCUS = L_PRIMARY;

    public static Color PRIMARY = L_PRIMARY;
    public static Color PRIMARY_HOVER = L_PRIMARY_HOVER;
    public static Color PRIMARY_LIGHT = L_PRIMARY_LIGHT;
    public static Color ACCENT_GOLD = L_ACCENT_GOLD;

    public static Color INK = L_INK;
    public static Color MUTED = L_MUTED;

    public static Color WARNING = L_WARNING;
    public static Color WARNING_BG = L_WARNING_BG;
    public static Color WARNING_BORDER = L_WARNING_BORDER;

    public static Color DANGER = L_DANGER;
    public static Color DANGER_HOVER = L_DANGER_HOVER;
    public static Color DANGER_BG = L_DANGER_BG;

    public static Color SUCCESS = L_SUCCESS;
    public static Color SUCCESS_BG = L_SUCCESS_BG;

    public static Color NEUTRAL_BG = L_NEUTRAL_BG;

    // Typography
    public static final String FONT_FAMILY = "Segoe UI";
    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_H2 = new Font(FONT_FAMILY, Font.BOLD, 17);
    public static final Font FONT_H3 = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_STAT = new Font(FONT_FAMILY, Font.BOLD, 30);

    private static boolean darkMode = false;
    private static final List<Runnable> themeListeners = new ArrayList<Runnable>();

    private Theme() {}

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static void addThemeListener(Runnable listener) {
        if (listener != null && !themeListeners.contains(listener)) {
            themeListeners.add(listener);
        }
    }

    public static void toggleDarkMode(Component root) {
        setDarkMode(!darkMode, root);
    }

    public static void setDarkMode(boolean dark, Component root) {
        if (darkMode == dark) {
            return;
        }
        Map<Integer, Color> remap = buildColorRemap(dark);
        darkMode = dark;
        applyPalette(dark);
        updateUiManagerDefaults();

        if (root != null) {
            applyRemapRecursive(root, remap);
            root.revalidate();
            root.repaint();
        }
        for (Runnable listener : new ArrayList<Runnable>(themeListeners)) {
            listener.run();
        }
    }

    private static void updateUiManagerDefaults() {
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.messageForeground", INK);
        UIManager.put("TextField.caretForeground", INK);
        UIManager.put("PasswordField.caretForeground", INK);
        UIManager.put("TextArea.caretForeground", INK);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", INK);
        UIManager.put("ComboBox.selectionBackground", PRIMARY_LIGHT);
        UIManager.put("ComboBox.selectionForeground", INK);
    }

    private static void applyPalette(boolean dark) {
        BG = dark ? D_BG : L_BG;
        SURFACE = dark ? D_SURFACE : L_SURFACE;
        HEADER_BG = dark ? D_HEADER_BG : L_HEADER_BG;
        BORDER = dark ? D_BORDER : L_BORDER;
        BORDER_FOCUS = dark ? D_ACCENT_GOLD : L_PRIMARY;
        PRIMARY = dark ? D_PRIMARY : L_PRIMARY;
        PRIMARY_HOVER = dark ? D_PRIMARY_HOVER : L_PRIMARY_HOVER;
        PRIMARY_LIGHT = dark ? D_PRIMARY_LIGHT : L_PRIMARY_LIGHT;
        ACCENT_GOLD = dark ? D_ACCENT_GOLD : L_ACCENT_GOLD;
        INK = dark ? D_INK : L_INK;
        MUTED = dark ? D_MUTED : L_MUTED;
        WARNING = dark ? D_WARNING : L_WARNING;
        WARNING_BG = dark ? D_WARNING_BG : L_WARNING_BG;
        WARNING_BORDER = dark ? D_WARNING_BORDER : L_WARNING_BORDER;
        DANGER = dark ? D_DANGER : L_DANGER;
        DANGER_HOVER = dark ? D_DANGER_HOVER : L_DANGER_HOVER;
        DANGER_BG = dark ? D_DANGER_BG : L_DANGER_BG;
        SUCCESS = dark ? D_SUCCESS : L_SUCCESS;
        SUCCESS_BG = dark ? D_SUCCESS_BG : L_SUCCESS_BG;
        NEUTRAL_BG = dark ? D_NEUTRAL_BG : L_NEUTRAL_BG;
    }

    private static Map<Integer, Color> buildColorRemap(boolean toDark) {
        Map<Integer, Color> map = new HashMap<Integer, Color>();
        pair(map, L_BG, D_BG, toDark);
        pair(map, L_SURFACE, D_SURFACE, toDark);
        pair(map, L_HEADER_BG, D_HEADER_BG, toDark);
        pair(map, L_BORDER, D_BORDER, toDark);
        pair(map, L_PRIMARY, D_PRIMARY, toDark);
        pair(map, L_PRIMARY_HOVER, D_PRIMARY_HOVER, toDark);
        pair(map, L_PRIMARY_LIGHT, D_PRIMARY_LIGHT, toDark);
        pair(map, L_ACCENT_GOLD, D_ACCENT_GOLD, toDark);
        pair(map, L_INK, D_INK, toDark);
        pair(map, L_MUTED, D_MUTED, toDark);
        pair(map, L_NEUTRAL_BG, D_NEUTRAL_BG, toDark);
        pair(map, L_WARNING, D_WARNING, toDark);
        pair(map, L_WARNING_BG, D_WARNING_BG, toDark);
        pair(map, L_WARNING_BORDER, D_WARNING_BORDER, toDark);
        pair(map, L_DANGER, D_DANGER, toDark);
        pair(map, L_DANGER_HOVER, D_DANGER_HOVER, toDark);
        pair(map, L_DANGER_BG, D_DANGER_BG, toDark);
        pair(map, L_SUCCESS, D_SUCCESS, toDark);
        pair(map, L_SUCCESS_BG, D_SUCCESS_BG, toDark);
        return map;
    }

    private static void pair(Map<Integer, Color> map, Color light, Color dark, boolean toDark) {
        if (toDark) {
            map.put(light.getRGB(), dark);
        } else {
            map.put(dark.getRGB(), light);
        }
    }

    private static Color mapped(Color c, Map<Integer, Color> remap) {
        if (c == null) {
            return null;
        }
        Color next = remap.get(c.getRGB());
        return next != null ? next : c;
    }

    private static Border remapBorder(Border b, Map<Integer, Color> remap) {
        if (b instanceof CompoundBorder) {
            CompoundBorder cb = (CompoundBorder) b;
            return new CompoundBorder(remapBorder(cb.getOutsideBorder(), remap), remapBorder(cb.getInsideBorder(), remap));
        }
        if (b instanceof LineBorder) {
            LineBorder lb = (LineBorder) b;
            Color next = mapped(lb.getLineColor(), remap);
            if (next != lb.getLineColor()) {
                return new LineBorder(next, lb.getThickness(), lb.getRoundedCorners());
            }
        }
        return b;
    }

    private static void applyRemapRecursive(Component comp, Map<Integer, Color> remap) {
        if (comp == null) {
            return;
        }
        // Keep dark Admin sidebar intact when switching global theme
        if ("FIXED_DARK_SIDEBAR".equals(comp.getName())) {
            return;
        }

        Color bg = comp.getBackground();
        if (bg != null) {
            Color nextBg = mapped(bg, remap);
            if (nextBg != bg) {
                comp.setBackground(nextBg);
            }
        }
        Color fg = comp.getForeground();
        if (fg != null) {
            boolean keepWhiteButtonText = comp instanceof StyledButton && Color.WHITE.equals(fg);
            if (!keepWhiteButtonText) {
                Color nextFg = mapped(fg, remap);
                if (nextFg != fg) {
                    comp.setForeground(nextFg);
                }
            }
        }

        if (comp instanceof JTextComponent) {
            JTextComponent tc = (JTextComponent) comp;
            tc.setCaretColor(INK);
            tc.setSelectionColor(PRIMARY_LIGHT);
            tc.setSelectedTextColor(INK);
            tc.setForeground(INK);
            tc.setBackground(SURFACE);
        }

        if (comp instanceof RoundedPanel) {
            RoundedPanel rp = (RoundedPanel) comp;
            rp.setBorderColor(mapped(rp.getBorderColor(), remap));
        } else if (comp instanceof StyledButton) {
            StyledButton sb = (StyledButton) comp;
            sb.remapColors(remap);
        } else if (comp instanceof ChipLabel) {
            ChipLabel cl = (ChipLabel) comp;
            cl.setPillBg(mapped(cl.getPillBg(), remap));
        } else if (comp instanceof JTable) {
            JTable tbl = (JTable) comp;
            tbl.setGridColor(BORDER);
            tbl.setSelectionBackground(PRIMARY_LIGHT);
            tbl.setSelectionForeground(INK);
            if (tbl.getTableHeader() != null) {
                tbl.getTableHeader().setBackground(HEADER_BG);
                tbl.getTableHeader().setForeground(MUTED);
                tbl.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
                tbl.getTableHeader().repaint();
            }
            tbl.repaint();
        } else if (comp instanceof JComboBox) {
            JComboBox<?> cb = (JComboBox<?>) comp;
            cb.setBackground(SURFACE);
            cb.setForeground(INK);
            cb.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
            Object popup = cb.getUI().getAccessibleChild(cb, 0);
            if (popup instanceof BasicComboPopup) {
                BasicComboPopup bcp = (BasicComboPopup) popup;
                bcp.setBorder(BorderFactory.createLineBorder(BORDER, 1));
                bcp.getList().setBackground(SURFACE);
                bcp.getList().setForeground(INK);
                bcp.getList().setSelectionBackground(PRIMARY_LIGHT);
                bcp.getList().setSelectionForeground(INK);
            }
            cb.repaint();
        } else if (comp instanceof javax.swing.JCheckBox) {
            javax.swing.JCheckBox chk = (javax.swing.JCheckBox) comp;
            chk.setOpaque(false);
            chk.setForeground(INK);
        } else if (comp instanceof JList) {
            JList<?> list = (JList<?>) comp;
            list.setBackground(SURFACE);
            list.setForeground(INK);
            list.setSelectionBackground(PRIMARY_LIGHT);
            list.setSelectionForeground(INK);
        } else if (comp instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) comp;
            sp.setBorder(BorderFactory.createLineBorder(BORDER, 1));
            if (sp.getViewport() != null) {
                sp.getViewport().setBackground(SURFACE);
            }
        } else if (comp instanceof JComponent) {
            JComponent jc = (JComponent) comp;
            Border b = jc.getBorder();
            if (b != null) {
                Border next = remapBorder(b, remap);
                if (next != b) {
                    jc.setBorder(next);
                }
            }
        }

        if (comp instanceof Container) {
            for (Component child : ((Container) comp).getComponents()) {
                applyRemapRecursive(child, remap);
            }
        }
    }

    // ---------------- Rounded Panel / Card ----------------

    public static class RoundedPanel extends JPanel {
        private int radius;
        private Color borderColor;
        private int borderWidth = 1;

        public RoundedPanel(int radius, Color bg, Color borderColor) {
            this.radius = radius;
            this.borderColor = borderColor;
            setBackground(bg);
            setOpaque(false);
        }

        public Color getBorderColor() {
            return borderColor;
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D rect = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, radius, radius);
            g2.setColor(getBackground());
            g2.fill(rect);
            if (borderColor != null && borderWidth > 0) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(borderWidth));
                g2.draw(rect);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ---------------- Buttons ----------------

    public static class StyledButton extends JButton {
        private Color baseBg;
        private Color hoverBg;
        private Color borderColor;
        private int radius = 8;
        private boolean hovered = false;

        public StyledButton(String text, Color baseBg, Color hoverBg, Color fg, Color borderColor) {
            super(text);
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.borderColor = borderColor;
            setForeground(fg);
            setFont(FONT_BODY_BOLD);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(8, 16, 8, 16));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void remapColors(Map<Integer, Color> remap) {
            baseBg = mapped(baseBg, remap);
            hoverBg = mapped(hoverBg, remap);
            borderColor = mapped(borderColor, remap);
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width + 12, 90), Math.max(d.height + 6, 38));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Color fill = !isEnabled() ? NEUTRAL_BG : (hovered ? hoverBg : baseBg);
            RoundRectangle2D rect = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, radius, radius);
            g2.setColor(fill);
            g2.fill(rect);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1));
                g2.draw(rect);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static StyledButton primaryButton(String text) {
        return new StyledButton(text, PRIMARY, PRIMARY_HOVER, Color.WHITE, null);
    }

    public static StyledButton secondaryButton(String text) {
        return new StyledButton(text, SURFACE, HEADER_BG, INK, BORDER);
    }

    public static StyledButton dangerButton(String text) {
        return new StyledButton(text, DANGER, DANGER_HOVER, Color.WHITE, null);
    }

    public static JButton linkButton(String text) {
        JButton b = new JButton(text);
        b.setFont(FONT_BODY_BOLD);
        b.setForeground(PRIMARY);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setMargin(new Insets(2, 4, 2, 4));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton themeToggleButton(Component root) {
        return themeToggleButton(root, false);
    }

    public static JButton themeToggleButton(Component root, boolean onDarkSidebar) {
        JButton btn = new JButton() {
            private boolean hovered = false;

            {
                setFont(FONT_SMALL_BOLD);
                setFocusPainted(false);
                setBorderPainted(false);
                setContentAreaFilled(false);
                setOpaque(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setMargin(new Insets(5, 10, 5, 12));
                setIconTextGap(7);
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(Math.max(d.width, 114), 32);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int h = getHeight();
                Color bg = onDarkSidebar
                        ? (hovered ? new Color(0x1B, 0x35, 0x5A) : new Color(0x11, 0x26, 0x44))
                        : (hovered ? PRIMARY_LIGHT : NEUTRAL_BG);
                Color stroke = onDarkSidebar
                        ? new Color(0x2D, 0x4B, 0x76)
                        : BORDER;
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, h - 1, h, h));
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, h - 1, h, h));
                g2.dispose();
                super.paintComponent(g);
            }
        };

        Runnable syncVisual = () -> {
            btn.setText(darkMode ? "Light Mode" : "Dark Mode");
            btn.setForeground(onDarkSidebar ? new Color(0xE2, 0xB0, 0x4A) : (darkMode ? ACCENT_GOLD : PRIMARY));
            btn.setIcon(createThemeIcon(!darkMode, onDarkSidebar ? new Color(0xE2, 0xB0, 0x4A) : ACCENT_GOLD));
            btn.repaint();
        };
        syncVisual.run();

        btn.addActionListener(e -> {
            Component target = root != null ? root : javax.swing.SwingUtilities.getWindowAncestor(btn);
            toggleDarkMode(target);
        });
        addThemeListener(syncVisual);
        return btn;
    }

    private static Icon createThemeIcon(boolean moon, Color color) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return 14;
            }

            @Override
            public int getIconHeight() {
                return 14;
            }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                if (moon) {
                    java.awt.geom.Area outer = new java.awt.geom.Area(
                            new java.awt.geom.Ellipse2D.Float(x + 1, y + 1, 12, 12));
                    java.awt.geom.Area cut = new java.awt.geom.Area(
                            new java.awt.geom.Ellipse2D.Float(x + 5, y - 1, 11, 11));
                    outer.subtract(cut);
                    g2.fill(outer);
                } else {
                    g2.fill(new java.awt.geom.Ellipse2D.Float(x + 4, y + 4, 6, 6));
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = x + 7;
                    int cy = y + 7;
                    for (int i = 0; i < 8; i++) {
                        double angle = i * Math.PI / 4.0;
                        int x1 = (int) Math.round(cx + Math.cos(angle) * 4.8);
                        int y1 = (int) Math.round(cy + Math.sin(angle) * 4.8);
                        int x2 = (int) Math.round(cx + Math.cos(angle) * 6.4);
                        int y2 = (int) Math.round(cy + Math.sin(angle) * 6.4);
                        g2.drawLine(x1, y1, x2, y2);
                    }
                }
                g2.dispose();
            }
        };
    }

    // ---------------- Inputs ----------------

    public static JTextField textField(String placeholder) {
        JTextField tf = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(MUTED);
                    g2.setFont(FONT_BODY);
                    int y = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
                    g2.drawString(placeholder, getInsets().left, y);
                    g2.dispose();
                }
            }
        };
        styleInput(tf);
        return tf;
    }

    public static JPasswordField passwordField() {
        JPasswordField pf = new JPasswordField();
        styleInput(pf);
        return pf;
    }

    public static void styleInput(JComponent comp) {
        comp.setFont(FONT_BODY);
        comp.setForeground(INK);
        comp.setBackground(SURFACE);
        Border inner = new EmptyBorder(8, 12, 8, 12);
        comp.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER, 1, true), inner));
        comp.setPreferredSize(new Dimension(240, 40));

        if (comp instanceof JTextComponent) {
            JTextComponent tc = (JTextComponent) comp;
            tc.setCaretColor(INK);
            tc.setSelectionColor(PRIMARY_LIGHT);
            tc.setSelectedTextColor(INK);
            tc.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    tc.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(BORDER_FOCUS, 2, true),
                            new EmptyBorder(7, 11, 7, 11)));
                    tc.setCaretColor(INK);
                }

                @Override
                public void focusLost(FocusEvent e) {
                    tc.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(BORDER, 1, true),
                            new EmptyBorder(8, 12, 8, 12)));
                }
            });
        }
    }

    public static <T> void styleCombo(JComboBox<T> combo) {
        combo.setFont(FONT_BODY);
        combo.setForeground(INK);
        combo.setBackground(SURFACE);
        combo.setOpaque(true);
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        combo.setPreferredSize(new Dimension(240, 40));

        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(SURFACE);
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        g2.setColor(MUTED);
                        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx - 5, cy - 2, cx, cy + 3);
                        g2.drawLine(cx, cy + 3, cx + 5, cy - 2);
                        g2.dispose();
                    }
                };
                arrow.setOpaque(false);
                arrow.setContentAreaFilled(false);
                arrow.setBorderPainted(false);
                arrow.setFocusPainted(false);
                arrow.setPreferredSize(new Dimension(28, 36));
                arrow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                return arrow;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                g.setColor(SURFACE);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected void configurePopup() {
                        super.configurePopup();
                        setBorder(BorderFactory.createLineBorder(BORDER, 1));
                        setOpaque(true);
                        setBackground(SURFACE);
                    }
                };
                popup.getList().setBackground(SURFACE);
                popup.getList().setForeground(INK);
                popup.getList().setSelectionBackground(PRIMARY_LIGHT);
                popup.getList().setSelectionForeground(INK);
                return popup;
            }
        });

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(FONT_BODY);
                lbl.setBorder(new EmptyBorder(6, 10, 6, 10));
                if (isSelected && index >= 0) {
                    lbl.setBackground(PRIMARY_LIGHT);
                    lbl.setForeground(INK);
                } else {
                    lbl.setBackground(SURFACE);
                    lbl.setForeground(INK);
                }
                return lbl;
            }
        });
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_SMALL_BOLD);
        l.setForeground(INK);
        return l;
    }

    // ---------------- Chip / Pill Badge ----------------

    public static class ChipLabel extends JLabel {
        private Color pillBg;

        public ChipLabel(String text, Color pillBg, Color textColor) {
            super(text, SwingConstants.CENTER);
            this.pillBg = pillBg;
            setForeground(textColor);
            setFont(FONT_SMALL_BOLD);
            setOpaque(false);
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        public Color getPillBg() {
            return pillBg;
        }

        public void setPillBg(Color pillBg) {
            this.pillBg = pillBg;
            repaint();
        }

        public void setChip(String text, Color pillBg, Color textColor) {
            setText(text);
            this.pillBg = pillBg;
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight();
            g2.setColor(pillBg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), h, h, h));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ---------------- Brand Logo (Readora — Damanhur University) ----------------

    public static JPanel createLogoMark(int size, int fontSize) {
        return AppLogo.createLogoPanel(size, true);
    }

    // ---------------- Table Styling ----------------

    public static void styleTable(JTable table, JScrollPane scrollPane) {
        table.setFont(FONT_BODY);
        table.setForeground(INK);
        table.setBackground(SURFACE);
        table.setRowHeight(44);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.setSelectionBackground(PRIMARY_LIGHT);
        table.setSelectionForeground(INK);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_SMALL_BOLD);
        header.setForeground(MUTED);
        header.setBackground(HEADER_BG);
        header.setPreferredSize(new Dimension(header.getWidth(), 42));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                                                           boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                lbl.setBackground(HEADER_BG);
                lbl.setForeground(MUTED);
                lbl.setFont(FONT_SMALL_BOLD);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                        new EmptyBorder(0, 14, 0, 10)));
                return lbl;
            }
        };
        header.setDefaultRenderer(headerRenderer);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                                                           boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                lbl.setFont(FONT_BODY);
                lbl.setForeground(INK);
                lbl.setBackground(isSel ? PRIMARY_LIGHT : SURFACE);
                lbl.setBorder(new EmptyBorder(0, 14, 0, 10));
                return lbl;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);

        if (scrollPane != null) {
            scrollPane.setBorder(BorderFactory.createLineBorder(BORDER, 1));
            scrollPane.getViewport().setBackground(SURFACE);
        }
    }

    /**
     * Renders a status pill chip inside a JTable cell based on text value.
     */
    public static DefaultTableCellRenderer chipCellRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JPanel cell = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 9));
                cell.setBackground(isSelected ? PRIMARY_LIGHT : SURFACE);
                String text = value == null ? "" : value.toString();
                Color bg = PRIMARY_LIGHT;
                Color fg = PRIMARY;
                if (text.equalsIgnoreCase("Overdue") || text.equalsIgnoreCase("Inactive")) {
                    bg = DANGER_BG;
                    fg = DANGER;
                } else if (text.equalsIgnoreCase("Active") || text.equalsIgnoreCase("Returned")) {
                    bg = SUCCESS_BG;
                    fg = SUCCESS;
                } else if (text.equalsIgnoreCase("Admin")) {
                    bg = WARNING_BG;
                    fg = WARNING;
                }
                ChipLabel chip = new ChipLabel(text, bg, fg);
                cell.add(chip);
                return cell;
            }
        };
    }

    /**
     * Renders an interactive-looking action text link (e.g. "Edit", "Return").
     */
    public static DefaultTableCellRenderer actionCellRenderer(Color color) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setFont(FONT_BODY_BOLD);
                lbl.setForeground(resolveDynamicColor(color));
                lbl.setBackground(isSelected ? PRIMARY_LIGHT : SURFACE);
                lbl.setBorder(new EmptyBorder(0, 14, 0, 10));
                return lbl;
            }
        };
    }

    private static Color resolveDynamicColor(Color color) {
        if (color == null) {
            return PRIMARY;
        }
        int rgb = color.getRGB();
        if (rgb == L_PRIMARY.getRGB() || rgb == D_PRIMARY.getRGB()) {
            return PRIMARY;
        }
        if (rgb == L_DANGER.getRGB() || rgb == D_DANGER.getRGB()) {
            return DANGER;
        }
        if (rgb == L_SUCCESS.getRGB() || rgb == D_SUCCESS.getRGB()) {
            return SUCCESS;
        }
        if (rgb == L_WARNING.getRGB() || rgb == D_WARNING.getRGB()) {
            return WARNING;
        }
        if (rgb == L_ACCENT_GOLD.getRGB() || rgb == D_ACCENT_GOLD.getRGB()) {
            return ACCENT_GOLD;
        }
        if (rgb == L_MUTED.getRGB() || rgb == D_MUTED.getRGB()) {
            return MUTED;
        }
        return color;
    }

    // ---------------- Dialogs ----------------

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Readora — Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String title, String message) {
        int res = JOptionPane.showConfirmDialog(parent, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return res == JOptionPane.YES_OPTION;
    }
}
