package ui.gui.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import models.SystemSettings;
import services.LibraryService;
import ui.gui.Theme;

/**
 * Admin System Settings view - persists library info & circulation policies in SQL Server.
 */
public class AdminSettingsView extends JPanel {

    private final LibraryService lib;

    private JTextField libNameField;
    private JTextField libEmailField;
    private JTextField libPhoneField;
    private JTextField libAddressField;
    private JTextField loanDaysField;
    private JTextField maxLoansField;
    private JTextField finePerDayField;
    private JLabel lastUpdatedLabel;

    public AdminSettingsView(LibraryService lib) {
        this.lib = lib;

        setBackground(Theme.BG);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("System Settings");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Configure library identity, borrowing duration, loan limits, and late fine rates");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        root.add(title);
        root.add(Box.createVerticalStrut(4));
        root.add(sub);
        root.add(Box.createVerticalStrut(22));

        JPanel cards = new JPanel(new GridLayout(1, 2, 20, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 360));
        cards.setAlignmentX(LEFT_ALIGNMENT);

        // Card 1: Library Information
        Theme.RoundedPanel infoCard = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        infoCard.setLayout(new BoxLayout(infoCard, BoxLayout.Y_AXIS));
        infoCard.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel c1Title = new JLabel("Library Information");
        c1Title.setFont(Theme.FONT_H2);
        c1Title.setForeground(Theme.INK);
        c1Title.setAlignmentX(LEFT_ALIGNMENT);

        libNameField = Theme.textField("Readora");
        libEmailField = Theme.textField("library@campus.edu");
        libPhoneField = Theme.textField("Contact phone");
        libAddressField = Theme.textField("Campus address");

        infoCard.add(c1Title);
        infoCard.add(Box.createVerticalStrut(16));
        addField(infoCard, "Library Name *", libNameField);
        infoCard.add(Box.createVerticalStrut(12));
        addField(infoCard, "Library Email", libEmailField);
        infoCard.add(Box.createVerticalStrut(12));
        addField(infoCard, "Phone Number", libPhoneField);
        infoCard.add(Box.createVerticalStrut(12));
        addField(infoCard, "Address", libAddressField);

        // Card 2: Circulation & Fine Policy
        Theme.RoundedPanel policyCard = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        policyCard.setLayout(new BoxLayout(policyCard, BoxLayout.Y_AXIS));
        policyCard.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel c2Title = new JLabel("Circulation & Fine Policy");
        c2Title.setFont(Theme.FONT_H2);
        c2Title.setForeground(Theme.INK);
        c2Title.setAlignmentX(LEFT_ALIGNMENT);

        loanDaysField = Theme.textField("14");
        maxLoansField = Theme.textField("3");
        finePerDayField = Theme.textField("5.00");

        policyCard.add(c2Title);
        policyCard.add(Box.createVerticalStrut(16));
        addField(policyCard, "Default Borrowing Duration (days) *", loanDaysField);
        policyCard.add(Box.createVerticalStrut(12));
        addField(policyCard, "Maximum Active Loans per Member *", maxLoansField);
        policyCard.add(Box.createVerticalStrut(12));
        addField(policyCard, "Late Fine Rate per Day *", finePerDayField);
        policyCard.add(Box.createVerticalStrut(14));

        lastUpdatedLabel = new JLabel(" ");
        lastUpdatedLabel.setFont(Theme.FONT_SMALL);
        lastUpdatedLabel.setForeground(Theme.MUTED);
        lastUpdatedLabel.setAlignmentX(LEFT_ALIGNMENT);
        policyCard.add(lastUpdatedLabel);

        cards.add(infoCard);
        cards.add(policyCard);
        root.add(cards);
        root.add(Box.createVerticalStrut(20));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(LEFT_ALIGNMENT);

        JButton saveBtn = Theme.primaryButton("Save Settings");
        saveBtn.addActionListener(e -> onSave());
        JButton reloadBtn = Theme.secondaryButton("Reset Unsaved Changes");
        reloadBtn.addActionListener(e -> refresh());

        btnRow.add(saveBtn);
        btnRow.add(reloadBtn);
        root.add(btnRow);

        add(root, BorderLayout.NORTH);
    }

    public void refresh() {
        try {
            SystemSettings s = lib.getSystemSettings();
            libNameField.setText(s.libraryName);
            libEmailField.setText(s.libraryEmail);
            libPhoneField.setText(s.libraryPhone);
            libAddressField.setText(s.libraryAddress);
            loanDaysField.setText(String.valueOf(s.defaultLoanDays));
            maxLoansField.setText(String.valueOf(s.maxActiveLoans));
            finePerDayField.setText(String.valueOf(s.finePerDay));
            lastUpdatedLabel.setText(s.updatedAt.isEmpty() ? "" : "Last updated: " + s.updatedAt);
        } catch (Exception e) {
            Theme.showError(this, "Failed to load settings: " + e.getMessage());
        }
    }

    private void onSave() {
        int days;
        int maxLoans;
        double fine;
        try {
            days = Integer.parseInt(loanDaysField.getText().trim());
            maxLoans = Integer.parseInt(maxLoansField.getText().trim());
            fine = Double.parseDouble(finePerDayField.getText().trim());
        } catch (NumberFormatException ex) {
            Theme.showError(this, "Duration, Max Loans, and Fine Rate must be valid numbers.");
            return;
        }

        SystemSettings s = new SystemSettings();
        s.libraryName = libNameField.getText().trim();
        s.libraryEmail = libEmailField.getText().trim();
        s.libraryPhone = libPhoneField.getText().trim();
        s.libraryAddress = libAddressField.getText().trim();
        s.defaultLoanDays = days;
        s.maxActiveLoans = maxLoans;
        s.finePerDay = fine;

        try {
            lib.saveSystemSettings(s);
            Theme.showInfo(this, "Settings Saved", "System settings saved and applied immediately.");
            refresh();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void addField(JPanel p, String label, JTextField field) {
        JLabel lbl = Theme.fieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.setAlignmentX(LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(5));
        p.add(field);
    }
}
