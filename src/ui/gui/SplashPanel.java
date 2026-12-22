package ui.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * 01 Splash screen - connects to SQL Server on startup and transitions to login.
 */
public class SplashPanel extends JPanel {

    private JLabel statusLabel;
    private JProgressBar progressBar;
    private JButton retryButton;

    public SplashPanel(Runnable onRetry) {
        setBackground(Theme.BG);
        setLayout(new GridBagLayout());

        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.SURFACE, Theme.BORDER);
        card.setPreferredSize(new Dimension(460, 350));
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JPanel logo = AppLogo.createLogoPanel(112, true);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Readora", SwingConstants.CENTER);
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel universityLabel = new JLabel("Damanhur University Library", SwingConstants.CENTER);
        universityLabel.setFont(Theme.FONT_SMALL_BOLD);
        universityLabel.setForeground(Theme.ACCENT_GOLD);
        universityLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        statusLabel = new JLabel("Connecting to SQL Server database...", SwingConstants.CENTER);
        statusLabel.setFont(Theme.FONT_BODY);
        statusLabel.setForeground(Theme.MUTED);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(320, 8));
        progressBar.setMaximumSize(new Dimension(320, 8));
        progressBar.setForeground(Theme.PRIMARY);
        progressBar.setBackground(Theme.PRIMARY_LIGHT);
        progressBar.setBorderPainted(false);
        progressBar.setAlignmentX(Component.CENTER_ALIGNMENT);

        retryButton = Theme.primaryButton("Retry Connection");
        retryButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        retryButton.setVisible(false);
        retryButton.addActionListener(e -> {
            setConnecting();
            if (onRetry != null) {
                onRetry.run();
            }
        });

        center.add(logo);
        center.add(Box.createVerticalStrut(14));
        center.add(title);
        center.add(Box.createVerticalStrut(4));
        center.add(universityLabel);
        center.add(Box.createVerticalStrut(10));
        center.add(statusLabel);
        center.add(Box.createVerticalStrut(24));
        center.add(progressBar);
        center.add(Box.createVerticalStrut(14));
        center.add(retryButton);

        card.add(center, BorderLayout.CENTER);
        add(card);
    }

    public void setConnecting() {
        statusLabel.setForeground(Theme.MUTED);
        statusLabel.setText("Connecting to SQL Server database...");
        progressBar.setVisible(true);
        retryButton.setVisible(false);
    }

    public void setError(String error) {
        statusLabel.setForeground(Theme.DANGER);
        statusLabel.setText("<html><center>Database connection failed.<br>" + escapeHtml(error) + "</center></html>");
        progressBar.setVisible(false);
        retryButton.setVisible(true);
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
