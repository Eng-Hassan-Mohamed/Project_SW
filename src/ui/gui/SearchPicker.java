package ui.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Searchable autocomplete input field with a live-filtered dropdown popup.
 */
public class SearchPicker<T> extends JPanel {

    private final JTextField inputField;
    private final JButton clearBtn;
    private final JPopupMenu popup;
    private final DefaultListModel<T> listModel;
    private final JList<T> resultList;

    private final List<T> allItems = new ArrayList<T>();
    private Function<T, String> displayFn;
    private Function<T, String> searchTextFn;
    private Function<T, Integer> idFn;

    private T selectedItem = null;
    private boolean suppressEvents = false;

    public SearchPicker(String placeholder,
                        Function<T, Integer> idFn,
                        Function<T, String> displayFn,
                        Function<T, String> searchTextFn) {
        this.idFn = idFn;
        this.displayFn = displayFn;
        this.searchTextFn = searchTextFn;

        setLayout(new BorderLayout());
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));
        setPreferredSize(new Dimension(240, 40));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        inputField = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(Theme.MUTED);
                    g2.setFont(Theme.FONT_BODY);
                    int y = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
                    g2.drawString(placeholder, getInsets().left, y);
                    g2.dispose();
                }
            }
        };
        inputField.setFont(Theme.FONT_BODY);
        inputField.setForeground(Theme.INK);
        inputField.setBackground(Theme.SURFACE);
        inputField.setCaretColor(Theme.INK);
        inputField.setSelectionColor(Theme.PRIMARY_LIGHT);
        inputField.setSelectedTextColor(Theme.INK);
        inputField.setBorder(new EmptyBorder(6, 12, 6, 4));

        clearBtn = new JButton("×");
        clearBtn.setFont(Theme.FONT_H3);
        clearBtn.setForeground(Theme.MUTED);
        clearBtn.setFocusPainted(false);
        clearBtn.setBorderPainted(false);
        clearBtn.setContentAreaFilled(false);
        clearBtn.setOpaque(false);
        clearBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clearBtn.setPreferredSize(new Dimension(32, 38));
        clearBtn.setVisible(false);
        clearBtn.setToolTipText("Clear selection");
        clearBtn.addActionListener(e -> {
            clearSelection();
            inputField.requestFocusInWindow();
            showMatchingPopup();
        });

        add(inputField, BorderLayout.CENTER);
        add(clearBtn, BorderLayout.EAST);

        listModel = new DefaultListModel<T>();
        resultList = new JList<T>(listModel);
        resultList.setFocusable(false);
        resultList.setFont(Theme.FONT_BODY);
        resultList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultList.setBackground(Theme.SURFACE);
        resultList.setFixedCellHeight(34);
        resultList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                T item = (T) value;
                lbl.setText(SearchPicker.this.displayFn.apply(item));
                lbl.setFont(Theme.FONT_BODY);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                lbl.setBackground(isSelected ? Theme.PRIMARY_LIGHT : Theme.SURFACE);
                lbl.setForeground(isSelected ? Theme.PRIMARY : Theme.INK);
                return lbl;
            }
        });

        JScrollPane scroll = new JScrollPane(resultList);
        scroll.setFocusable(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);

        popup = new JPopupMenu();
        popup.setFocusable(false);
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        popup.setLayout(new BorderLayout());
        popup.add(scroll, BorderLayout.CENTER);

        wireEvents();
    }

    private void wireEvents() {
        inputField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onTextEdited(); }
            @Override public void removeUpdate(DocumentEvent e) { onTextEdited(); }
            @Override public void changedUpdate(DocumentEvent e) { onTextEdited(); }
        });

        inputField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                setBorder(BorderFactory.createLineBorder(Theme.BORDER_FOCUS, 1, true));
                SwingUtilities.invokeLater(() -> {
                    if (inputField.isFocusOwner()) {
                        showMatchingPopup();
                    }
                });
            }

            @Override
            public void focusLost(FocusEvent e) {
                setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));
                SwingUtilities.invokeLater(() -> {
                    if (!inputField.isFocusOwner()) {
                        popup.setVisible(false);
                    }
                });
            }
        });

        inputField.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showMatchingPopup();
            }
        });

        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_DOWN) {
                    if (!popup.isVisible()) {
                        showMatchingPopup();
                    } else if (listModel.getSize() > 0) {
                        int idx = Math.min(resultList.getSelectedIndex() + 1, listModel.getSize() - 1);
                        resultList.setSelectedIndex(idx);
                        resultList.ensureIndexIsVisible(idx);
                    }
                    e.consume();
                } else if (code == KeyEvent.VK_UP) {
                    if (popup.isVisible() && listModel.getSize() > 0) {
                        int idx = Math.max(resultList.getSelectedIndex() - 1, 0);
                        resultList.setSelectedIndex(idx);
                        resultList.ensureIndexIsVisible(idx);
                    }
                    e.consume();
                } else if (code == KeyEvent.VK_ENTER) {
                    if (popup.isVisible() && listModel.getSize() > 0) {
                        int idx = resultList.getSelectedIndex();
                        if (idx < 0) idx = 0;
                        selectItem(listModel.getElementAt(idx));
                        e.consume();
                    }
                } else if (code == KeyEvent.VK_ESCAPE) {
                    popup.setVisible(false);
                    e.consume();
                }
            }
        });

        resultList.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = resultList.locationToIndex(e.getPoint());
                if (idx >= 0 && idx < listModel.getSize()) {
                    resultList.setSelectedIndex(idx);
                }
            }
        });

        resultList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int idx = resultList.locationToIndex(e.getPoint());
                if (idx >= 0 && idx < listModel.getSize()) {
                    selectItem(listModel.getElementAt(idx));
                }
            }
        });
    }

    private void onTextEdited() {
        if (suppressEvents) {
            return;
        }
        selectedItem = null;
        clearBtn.setVisible(!inputField.getText().isEmpty());
        if (inputField.isFocusOwner()) {
            showMatchingPopup();
        }
    }

    private void showMatchingPopup() {
        String query = inputField.getText().trim().toLowerCase();
        listModel.clear();
        for (T item : allItems) {
            String hay = searchTextFn.apply(item).toLowerCase();
            if (query.isEmpty() || hay.contains(query)) {
                listModel.addElement(item);
            }
        }
        if (listModel.isEmpty()) {
            popup.setVisible(false);
            return;
        }
        resultList.setSelectedIndex(0);
        int rows = Math.min(listModel.getSize(), 7);
        int width = Math.max(getWidth(), 240);
        int height = rows * 34 + 4;
        popup.setPopupSize(width, height);
        if (!popup.isVisible() && isShowing()) {
            popup.show(this, 0, getHeight() + 2);
            inputField.requestFocusInWindow();
        } else if (popup.isVisible()) {
            popup.revalidate();
            popup.repaint();
        }
    }

    public void selectItem(T item) {
        suppressEvents = true;
        selectedItem = item;
        inputField.setText(item == null ? "" : displayFn.apply(item));
        clearBtn.setVisible(item != null);
        suppressEvents = false;
        popup.setVisible(false);
    }

    public void clearSelection() {
        selectItem(null);
    }

    public void setItems(List<T> items) {
        Integer prevId = selectedItem != null ? idFn.apply(selectedItem) : null;
        allItems.clear();
        if (items != null) {
            allItems.addAll(items);
        }
        if (prevId != null) {
            T match = findById(prevId);
            if (match != null) {
                selectItem(match);
            } else {
                clearSelection();
            }
        }
    }

    /**
     * Returns the selected item, or resolves an exact ID/single match if the user typed without clicking.
     */
    public T getSelectedItem() {
        if (selectedItem != null) {
            return selectedItem;
        }
        String raw = inputField.getText().trim();
        if (raw.isEmpty()) {
            return null;
        }
        // Try parsing as numeric ID (e.g. "3" or "#3")
        String numPart = raw.startsWith("#") ? raw.substring(1).trim() : raw;
        try {
            int id = Integer.parseInt(numPart);
            T byId = findById(id);
            if (byId != null) {
                return byId;
            }
        } catch (NumberFormatException ignored) {
            // fall through to text match
        }
        // Check for exact display match or unique search match
        String q = raw.toLowerCase();
        List<T> matches = new ArrayList<T>();
        for (T item : allItems) {
            if (displayFn.apply(item).equalsIgnoreCase(raw)) {
                return item;
            }
            if (searchTextFn.apply(item).toLowerCase().contains(q)) {
                matches.add(item);
            }
        }
        return matches.size() == 1 ? matches.get(0) : null;
    }

    public void focusInput() {
        inputField.requestFocusInWindow();
    }

    private T findById(int id) {
        for (T item : allItems) {
            if (idFn.apply(item) == id) {
                return item;
            }
        }
        return null;
    }
}
