package ui.gui.admin;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

import models.BookBorrowStat;
import models.CategoryStat;
import models.MonthlyStat;
import models.Stats;
import ui.gui.Theme;

/**
 * Custom lightweight Java2D chart components backed by real SQL Server data.
 */
public final class AdminCharts {

    private static final Color[] PALETTE = new Color[] {
            new Color(0x3B, 0x82, 0xF6),
            new Color(0xC8, 0x92, 0x1F),
            new Color(0x0D, 0x94, 0x88),
            new Color(0x63, 0x66, 0xF1),
            new Color(0x02, 0x84, 0xC7),
            new Color(0xE1, 0x1D, 0x48)
    };

    private AdminCharts() {}

    /**
     * Vertical grouped bar chart: Monthly Issued vs Returned loans.
     */
    public static class MonthlyActivityChart extends JPanel {
        private List<MonthlyStat> data = new ArrayList<MonthlyStat>();

        public MonthlyActivityChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(420, 220));
        }

        public void setData(List<MonthlyStat> data) {
            this.data = data != null ? data : new ArrayList<MonthlyStat>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (data.isEmpty()) {
                drawEmpty(g2, w, h, "No borrowing records yet");
                g2.dispose();
                return;
            }

            // Legend at top right
            g2.setFont(Theme.FONT_SMALL);
            drawLegendItem(g2, w - 165, 10, Theme.PRIMARY, "Issued");
            drawLegendItem(g2, w - 88, 10, Theme.SUCCESS, "Returned");

            int padLeft = 36;
            int padRight = 16;
            int padTop = 34;
            int padBottom = 34;
            int plotW = Math.max(40, w - padLeft - padRight);
            int plotH = Math.max(40, h - padTop - padBottom);

            int maxVal = 1;
            for (MonthlyStat m : data) {
                maxVal = Math.max(maxVal, Math.max(m.issuedCount, m.returnedCount));
            }

            // Horizontal gridlines
            g2.setFont(Theme.FONT_SMALL);
            for (int i = 0; i <= 4; i++) {
                int y = padTop + plotH - (plotH * i / 4);
                g2.setColor(Theme.BORDER);
                g2.drawLine(padLeft, y, padLeft + plotW, y);
                g2.setColor(Theme.MUTED);
                int tick = (int) Math.round(maxVal * (i / 4.0));
                String lbl = String.valueOf(tick);
                int sw = g2.getFontMetrics().stringWidth(lbl);
                g2.drawString(lbl, padLeft - sw - 8, y + 4);
            }

            int n = data.size();
            int groupW = plotW / Math.max(n, 1);
            int barW = Math.max(10, Math.min(22, (groupW - 14) / 2));

            for (int i = 0; i < n; i++) {
                MonthlyStat m = data.get(i);
                int cx = padLeft + i * groupW + groupW / 2;

                int h1 = (int) Math.round((m.issuedCount / (double) maxVal) * plotH);
                int h2 = (int) Math.round((m.returnedCount / (double) maxVal) * plotH);

                g2.setColor(Theme.PRIMARY);
                g2.fill(new RoundRectangle2D.Float(cx - barW - 2, padTop + plotH - h1, barW, h1, 5, 5));

                g2.setColor(Theme.SUCCESS);
                g2.fill(new RoundRectangle2D.Float(cx + 2, padTop + plotH - h2, barW, h2, 5, 5));

                // Value labels above bars
                g2.setColor(Theme.INK);
                String v1 = String.valueOf(m.issuedCount);
                String v2 = String.valueOf(m.returnedCount);
                if (m.issuedCount > 0) {
                    g2.drawString(v1, cx - barW - 2 + (barW - g2.getFontMetrics().stringWidth(v1)) / 2,
                            padTop + plotH - h1 - 4);
                }
                if (m.returnedCount > 0) {
                    g2.drawString(v2, cx + 2 + (barW - g2.getFontMetrics().stringWidth(v2)) / 2,
                            padTop + plotH - h2 - 4);
                }

                // Month label
                g2.setColor(Theme.MUTED);
                String ml = m.month;
                int mw = g2.getFontMetrics().stringWidth(ml);
                g2.drawString(ml, cx - mw / 2, padTop + plotH + 18);
            }

            g2.dispose();
        }
    }

    /**
     * Horizontal bar chart for Most Borrowed Books.
     */
    public static class MostBorrowedChart extends JPanel {
        private List<BookBorrowStat> data = new ArrayList<BookBorrowStat>();

        public MostBorrowedChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(420, 220));
        }

        public void setData(List<BookBorrowStat> data) {
            this.data = data != null ? data : new ArrayList<BookBorrowStat>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (data.isEmpty()) {
                drawEmpty(g2, w, h, "No books found");
                g2.dispose();
                return;
            }

            int max = 1;
            for (BookBorrowStat b : data) {
                max = Math.max(max, b.borrowCount);
            }

            int count = Math.min(data.size(), 5);
            int rowH = Math.max(34, (h - 12) / Math.max(count, 1));
            for (int i = 0; i < count; i++) {
                BookBorrowStat b = data.get(i);
                int y = 6 + i * rowH;

                g2.setFont(Theme.FONT_SMALL_BOLD);
                g2.setColor(Theme.INK);
                String title = fitText(b.title, g2.getFontMetrics(), w - 100);
                g2.drawString(title, 0, y + 12);

                String val = b.borrowCount + (b.borrowCount == 1 ? " loan" : " loans");
                g2.setFont(Theme.FONT_SMALL);
                g2.setColor(Theme.MUTED);
                int vw = g2.getFontMetrics().stringWidth(val);
                g2.drawString(val, w - vw - 4, y + 12);

                int barY = y + 18;
                int barW = Math.max(40, w - 4);
                g2.setColor(Theme.NEUTRAL_BG);
                g2.fill(new RoundRectangle2D.Float(0, barY, barW, 8, 8, 8));

                int fillW = b.borrowCount == 0 ? 0 : Math.max(8, (int) Math.round((b.borrowCount / (double) max) * barW));
                g2.setColor(PALETTE[i % PALETTE.length]);
                if (fillW > 0) {
                    g2.fill(new RoundRectangle2D.Float(0, barY, fillW, 8, 8, 8));
                }
            }
            g2.dispose();
        }
    }

    /**
     * Category distribution progress bars (Total copies share across categories).
     */
    public static class CategoryDistributionChart extends JPanel {
        private List<CategoryStat> data = new ArrayList<CategoryStat>();

        public CategoryDistributionChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(420, 220));
        }

        public void setData(List<CategoryStat> data) {
            this.data = data != null ? data : new ArrayList<CategoryStat>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (data.isEmpty()) {
                drawEmpty(g2, w, h, "No categories found");
                g2.dispose();
                return;
            }

            int totalAll = 0;
            for (CategoryStat c : data) {
                totalAll += c.totalCopies;
            }
            if (totalAll == 0) totalAll = 1;

            int count = Math.min(data.size(), 5);
            int rowH = Math.max(34, (h - 12) / Math.max(count, 1));
            for (int i = 0; i < count; i++) {
                CategoryStat c = data.get(i);
                int y = 6 + i * rowH;

                g2.setFont(Theme.FONT_SMALL_BOLD);
                g2.setColor(Theme.INK);
                String name = fitText(c.categoryName + " (" + c.titlesCount + " titles)", g2.getFontMetrics(), w - 120);
                g2.drawString(name, 0, y + 12);

                int pct = (int) Math.round((c.totalCopies * 100.0) / totalAll);
                String right = c.totalCopies + " copies (" + pct + "%)";
                g2.setFont(Theme.FONT_SMALL);
                g2.setColor(Theme.MUTED);
                int rw = g2.getFontMetrics().stringWidth(right);
                g2.drawString(right, w - rw - 4, y + 12);

                int barY = y + 18;
                int barW = Math.max(40, w - 4);
                g2.setColor(Theme.NEUTRAL_BG);
                g2.fill(new RoundRectangle2D.Float(0, barY, barW, 8, 8, 8));

                int fillW = c.totalCopies == 0 ? 0 : Math.max(8, (int) Math.round((c.totalCopies / (double) totalAll) * barW));
                g2.setColor(PALETTE[i % PALETTE.length]);
                if (fillW > 0) {
                    g2.fill(new RoundRectangle2D.Float(0, barY, fillW, 8, 8, 8));
                }
            }
            g2.dispose();
        }
    }

    /**
     * Inventory breakdown bar & availability percentage gauge.
     */
    public static class InventoryStatsChart extends JPanel {
        private Stats stats = new Stats();

        public InventoryStatsChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(420, 220));
        }

        public void setStats(Stats stats) {
            this.stats = stats != null ? stats : new Stats();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int total = Math.max(stats.copies, 1);
            int avail = stats.availableCopies;
            int onTimeBorrowed = Math.max(0, stats.borrowedCopies - stats.overdueLoans);
            int overdue = Math.min(stats.overdueLoans, stats.borrowedCopies);

            int availPct = stats.copies == 0 ? 0 : (int) Math.round((avail * 100.0) / total);

            // Big availability KPI
            g2.setFont(Theme.FONT_STAT);
            g2.setColor(Theme.INK);
            g2.drawString(availPct + "% Available", 0, 32);

            g2.setFont(Theme.FONT_SMALL);
            g2.setColor(Theme.MUTED);
            g2.drawString(avail + " of " + stats.copies + " total copies currently on shelf", 0, 52);

            // Stacked horizontal bar
            int barY = 72;
            int barW = Math.max(80, w - 4);
            int barH = 22;
            g2.setColor(Theme.NEUTRAL_BG);
            g2.fill(new RoundRectangle2D.Float(0, barY, barW, barH, 10, 10));

            int x = 0;
            int wAvail = (int) Math.round((avail / (double) total) * barW);
            int wBorrowed = (int) Math.round((onTimeBorrowed / (double) total) * barW);
            int wOverdue = Math.max(0, barW - wAvail - wBorrowed);
            if (overdue == 0) {
                wOverdue = 0;
            }

            if (wAvail > 0) {
                g2.setColor(Theme.SUCCESS);
                g2.fill(new RoundRectangle2D.Float(x, barY, wAvail, barH, 8, 8));
                x += wAvail;
            }
            if (wBorrowed > 0) {
                g2.setColor(Theme.PRIMARY);
                g2.fillRect(x, barY, wBorrowed, barH);
                x += wBorrowed;
            }
            if (wOverdue > 0) {
                g2.setColor(Theme.DANGER);
                g2.fill(new RoundRectangle2D.Float(x, barY, wOverdue, barH, 8, 8));
            }

            // Breakdown rows
            int rowY = 122;
            drawMetricRow(g2, 0, rowY, w, Theme.SUCCESS, "Available Copies", avail);
            drawMetricRow(g2, 0, rowY + 30, w, Theme.PRIMARY, "Active On-Loan Copies", stats.borrowedCopies);
            drawMetricRow(g2, 0, rowY + 60, w, Theme.DANGER, "Overdue Loans", stats.overdueLoans);

            g2.dispose();
        }

        private void drawMetricRow(Graphics2D g2, int x, int y, int w, Color dot, String label, int val) {
            g2.setColor(dot);
            g2.fillOval(x, y - 9, 10, 10);
            g2.setFont(Theme.FONT_BODY);
            g2.setColor(Theme.INK);
            g2.drawString(label, x + 18, y);
            g2.setFont(Theme.FONT_BODY_BOLD);
            String v = String.valueOf(val);
            int vw = g2.getFontMetrics().stringWidth(v);
            g2.drawString(v, w - vw - 4, y);
        }
    }

    private static void drawLegendItem(Graphics2D g2, int x, int y, Color c, String text) {
        g2.setColor(c);
        g2.fillRoundRect(x, y, 10, 10, 3, 3);
        g2.setColor(Theme.MUTED);
        g2.drawString(text, x + 15, y + 9);
    }

    private static void drawEmpty(Graphics2D g2, int w, int h, String msg) {
        g2.setFont(Theme.FONT_BODY);
        g2.setColor(Theme.MUTED);
        int sw = g2.getFontMetrics().stringWidth(msg);
        g2.drawString(msg, (w - sw) / 2, h / 2);
    }

    private static String fitText(String text, FontMetrics fm, int maxWidth) {
        if (text == null) return "";
        if (fm.stringWidth(text) <= maxWidth) return text;
        String s = text;
        while (s.length() > 3 && fm.stringWidth(s + "...") > maxWidth) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "...";
    }
}
