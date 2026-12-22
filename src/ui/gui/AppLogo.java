package ui.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JPanel;

/**
 * Loads and renders the Readora (Damanhur University) desktop application logo
 * across window icons, splash screen, login screen, and navigation sidebars.
 */
public final class AppLogo {

    private static final String CLASSPATH_PATH = "/resources/readora-logo.jpg";
    private static final String FILE_FALLBACK_PATH = "src/resources/readora-logo.jpg";
    private static BufferedImage cachedImage = null;
    private static boolean attemptedLoad = false;

    private AppLogo() {}

    public static BufferedImage getImage() {
        if (attemptedLoad) {
            return cachedImage;
        }
        attemptedLoad = true;
        try (InputStream stream = AppLogo.class.getResourceAsStream(CLASSPATH_PATH)) {
            if (stream != null) {
                cachedImage = ImageIO.read(stream);
                if (cachedImage != null) {
                    return cachedImage;
                }
            }
        } catch (Exception ex) {
            System.err.println("Warning: could not read logo from classpath: " + ex.getMessage());
        }
        try {
            File file = new File(FILE_FALLBACK_PATH);
            if (file.exists()) {
                cachedImage = ImageIO.read(file);
            }
        } catch (Exception ex) {
            System.err.println("Warning: could not read logo from file: " + ex.getMessage());
        }
        return cachedImage;
    }

    public static List<Image> getWindowIcons() {
        List<Image> icons = new ArrayList<Image>();
        BufferedImage base = getImage();
        if (base == null) {
            return icons;
        }
        int[] sizes = {16, 32, 48, 64, 128};
        for (int size : sizes) {
            icons.add(scaleHighQuality(base, size, size));
        }
        return icons;
    }

    public static BufferedImage scaleHighQuality(BufferedImage src, int width, int height) {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Preserve aspect ratio with white rounded tile backing
        int arc = Math.max(4, width / 5);
        g2.setColor(Color.WHITE);
        g2.fill(new RoundRectangle2D.Float(0, 0, width, height, arc, arc));

        int pad = Math.max(1, width / 20);
        int availW = width - pad * 2;
        int availH = height - pad * 2;
        double scale = Math.min((double) availW / src.getWidth(), (double) availH / src.getHeight());
        int drawW = (int) Math.round(src.getWidth() * scale);
        int drawH = (int) Math.round(src.getHeight() * scale);
        int x = (width - drawW) / 2;
        int y = (height - drawH) / 2;

        g2.setClip(new RoundRectangle2D.Float(0, 0, width, height, arc, arc));
        g2.drawImage(src, x, y, drawW, drawH, null);
        g2.dispose();
        return out;
    }

    /**
     * Renders the logo inside a clean rounded white tile with subtle gold/border accent
     * so it stays crisp in both Light Mode and Dark Mode.
     */
    public static JPanel createLogoPanel(int size) {
        return createLogoPanel(size, true);
    }

    public static JPanel createLogoPanel(int size, boolean showAccentBorder) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                int w = getWidth();
                int h = getHeight();
                int arc = Math.max(10, Math.min(w, h) / 5);

                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, arc, arc));

                BufferedImage img = getImage();
                if (img != null) {
                    int pad = Math.max(2, Math.min(w, h) / 16);
                    int availW = w - pad * 2;
                    int availH = h - pad * 2;
                    double scale = Math.min((double) availW / img.getWidth(), (double) availH / img.getHeight());
                    int drawW = (int) Math.round(img.getWidth() * scale);
                    int drawH = (int) Math.round(img.getHeight() * scale);
                    int x = (w - drawW) / 2;
                    int y = (h - drawH) / 2;
                    g2.setClip(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, arc, arc));
                    g2.drawImage(img, x, y, drawW, drawH, null);
                    g2.setClip(null);
                }

                if (showAccentBorder) {
                    g2.setColor(Theme.ACCENT_GOLD);
                    g2.setStroke(new BasicStroke(Math.max(1f, size >= 72 ? 1.8f : 1.2f)));
                    g2.draw(new RoundRectangle2D.Float(0.75f, 0.75f, w - 2f, h - 2f, arc, arc));
                }
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        Dimension dim = new Dimension(size, size);
        panel.setPreferredSize(dim);
        panel.setMinimumSize(dim);
        panel.setMaximumSize(dim);
        return panel;
    }
}
