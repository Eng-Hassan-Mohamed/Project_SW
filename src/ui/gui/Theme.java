package ui.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Design tokens and reusable Swing components matching the Figma design system.
 */
public final class Theme {

    // Colors from Figma design tokens
    public static final Color BG = new Color(0xF5, 0xF7, 0xFA);
    public static final Color SURFACE = Color.WHITE;
    public static final Color HEADER_BG = new Color(0xF9, 0xFA, 0xFB);
    public static final Color BORDER = new Color(0xE5, 0xE7, 0xEB);
    public static final Color BORDER_FOCUS = new Color(0x1F, 0x5F, 0xA8);

    public static final Color PRIMARY = new Color(0x1F, 0x5F, 0xA8);
    public static final Color PRIMARY_HOVER = new Color(0x18, 0x4E, 0x8C);
    public static final Color PRIMARY_LIGHT = new Color(0xE8, 0xF0, 0xFA);

    public static final Color INK = new Color(0x1F, 0x29, 0x37);
    public static final Color MUTED = new Color(0x6B, 0x72, 0x80);

    public static final Color WARNING = new Color(0xB5, 0x47, 0x08);
    public static final Color WARNING_BG = new Color(0xFF, 0xFA, 0xEB);
    public static final Color WARNING_BORDER = new Color(0xFE, 0xDF, 0x89);

    public static final Color DANGER = new Color(0xB4, 0x23, 0x18);
    public static final Color DANGER_HOVER = new Color(0x91, 0x20, 0x18);
    public static final Color DANGER_BG = new Color(0xFE, 0xF3, 0xF2);

    public static final Color SUCCESS = new Color(0x02, 0x7A, 0x48);
    public static final Color SUCCESS_BG = new Color(0xEC, 0xFD, 0xF3);

    public static final Color NEUTRAL_BG = new Color(0xF3, 0xF4, 0xF6);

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

    private Theme() {}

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
        Border outer = BorderFactory.createLineBorder(BORDER, 1, true);
        Border inner = new EmptyBorder(8, 12, 8, 12);
        comp.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        comp.setPreferredSize(new Dimension(240, 40));
    }

    public static <T> void styleCombo(JComboBox<T> combo) {
        combo.setFont(FONT_BODY);
        combo.setForeground(INK);
        combo.setBackground(SURFACE);
        combo.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        combo.setPreferredSize(new Dimension(240, 40));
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

    // ---------------- Logo Mark ("L") ----------------

    public static JPanel createLogoMark(int size, int fontSize) {
        RoundedPanel logo = new RoundedPanel(10, PRIMARY, null);
        logo.setPreferredSize(new Dimension(size, size));
        logo.setMinimumSize(new Dimension(size, size));
        logo.setMaximumSize(new Dimension(size, size));
        logo.setLayout(new java.awt.GridBagLayout());
        JLabel l = new JLabel("L");
        l.setFont(new Font(FONT_FAMILY, Font.BOLD, fontSize));
        l.setForeground(Color.WHITE);
        logo.add(l);
        return logo;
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
                lbl.setForeground(color);
                lbl.setBackground(isSelected ? PRIMARY_LIGHT : SURFACE);
                lbl.setBorder(new EmptyBorder(0, 14, 0, 10));
                return lbl;
            }
        };
    }

    // ---------------- Dialogs ----------------

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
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
