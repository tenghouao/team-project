package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Path2D;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxEditor;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.plaf.basic.ComboPopup;

final class PlannerControls {
    static final int HEIGHT = 38;
    private static final int ARC = 18;
    private static final Color FOCUS = new Color(0x37977D);
    private static final Color SOFT_GREEN = new Color(0xE6F3EC);
    private static final Color SOFT_RED = new Color(0xFCEEEE);
    private static final Color RED = new Color(0xB94A48);
    private static final Color DISABLED = new Color(0xEEF2EF);
    private static final Color DISABLED_INK = new Color(0x596E67);

    private PlannerControls() {
    }

    static JButton primary(String text) {
        return button(text, Color.WHITE, PlannerStyle.GREEN, new Color(0x18745D), new Color(0x0D5140), null);
    }

    static JButton edit(String text) {
        return button(text, PlannerStyle.GREEN, SOFT_GREEN, new Color(0xD8EDE2), new Color(0xC9E3D6), null);
    }

    static JButton delete(String text) {
        return button(text, RED, SOFT_RED, new Color(0xF8E0DF), new Color(0xF3D3D1), null);
    }

    static JButton neutral(String text) {
        return button(text, PlannerStyle.INK, Color.WHITE, PlannerStyle.PAGE, PlannerStyle.LINE, PlannerStyle.LINE);
    }

    private static JButton button(String text, Color ink, Color fill, Color hover, Color pressed, Color outline) {
        JButton result = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Color background = fill;
                if (!isEnabled()) {
                    background = DISABLED;
                } else if (getModel().isPressed() && getModel().isArmed()) {
                    background = pressed;
                } else if (getModel().isRollover()) {
                    background = hover;
                }
                paintShape(graphics, this, background, isFocusOwner() ? FOCUS : outline, isFocusOwner());
                super.paintComponent(graphics);
            }

            @Override
            public void setEnabled(boolean enabled) {
                super.setEnabled(enabled);
                setForeground(enabled ? ink : DISABLED_INK);
            }
        };
        result.setUI(new BasicButtonUI() {
            @Override
            protected void paintText(Graphics graphics, AbstractButton button, Rectangle bounds, String label) {
                graphics.setColor(button.getForeground());
                BasicGraphicsUtils.drawStringUnderlineCharAt(graphics, label, button.getDisplayedMnemonicIndex(),
                        bounds.x, bounds.y + graphics.getFontMetrics().getAscent());
            }
        });
        result.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        result.setFont(result.getFont().deriveFont(Font.BOLD, 13f));
        result.setForeground(ink);
        result.setContentAreaFilled(false);
        result.setFocusPainted(false);
        result.setOpaque(false);
        result.setRolloverEnabled(true);
        return result;
    }

    static JTextField textField(String text, int columns) {
        JTextField field = new JTextField(text, columns) {
            @Override
            protected void paintComponent(Graphics graphics) {
                paintShape(graphics, this, surface(this), null, false);
                super.paintComponent(graphics);
            }
        };
        styleText(field);
        field.setBorder(new Outline(7, 11));
        focusRepaint(field, field);
        return field;
    }

    static <T> JComboBox<T> combo(T[] choices) {
        JComboBox<T> combo = new JComboBox<>(choices) {
            @Override
            protected void paintComponent(Graphics graphics) {
                paintShape(graphics, this, surface(this), null, false);
                super.paintComponent(graphics);
            }
        };
        combo.setOpaque(false);
        combo.setBackground(Color.WHITE);
        combo.setForeground(PlannerStyle.INK);
        combo.setFont(combo.getFont().deriveFont(Font.PLAIN, 13f));
        combo.setUI(new ComboUi());
        combo.setBorder(new Outline(0, 0));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, false);
                label.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
                label.setForeground(selected && index >= 0 ? PlannerStyle.GREEN : PlannerStyle.INK);
                label.setBackground(selected && index >= 0 ? SOFT_GREEN : Color.WHITE);
                label.setOpaque(index >= 0);
                return label;
            }
        });
        focusRepaint(combo, combo);
        focusRepaint(combo.getEditor().getEditorComponent(), combo);
        return combo;
    }

    static JSpinner spinner(SpinnerNumberModel model) {
        JSpinner spinner = new JSpinner(model) {
            @Override
            protected void paintComponent(Graphics graphics) {
                paintShape(graphics, this, surface(this), null, false);
                super.paintComponent(graphics);
            }
        };
        spinner.setOpaque(false);
        spinner.setUI(new BasicSpinnerUI() {
            @Override
            protected Component createNextButton() {
                JButton button = arrow(true);
                button.setName("Spinner.nextButton");
                installNextButtonListeners(button);
                return button;
            }

            @Override
            protected Component createPreviousButton() {
                JButton button = arrow(false);
                button.setName("Spinner.previousButton");
                installPreviousButtonListeners(button);
                return button;
            }
        });
        spinner.setBorder(new Outline(0, 0));
        JComponent editor = spinner.getEditor();
        editor.setOpaque(false);
        JFormattedTextField field = ((JSpinner.DefaultEditor) editor).getTextField();
        styleText(field);
        field.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 6));
        focusRepaint(field, spinner);
        return spinner;
    }

    static JCheckBox checkBox(String text) {
        JCheckBox check = new JCheckBox(text);
        check.setIcon(new CheckIcon());
        check.setIconTextGap(6);
        check.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        check.setForeground(PlannerStyle.INK);
        check.setFont(check.getFont().deriveFont(Font.PLAIN, 13f));
        check.setOpaque(false);
        check.setFocusPainted(false);
        check.setRolloverEnabled(true);
        return check;
    }

    static void styleList(JList<?> list) {
        list.setBackground(Color.WHITE);
        list.setForeground(PlannerStyle.INK);
        list.setSelectionBackground(SOFT_GREEN);
        list.setSelectionForeground(PlannerStyle.GREEN);
        list.setFont(list.getFont().deriveFont(Font.PLAIN, 13f));
        list.setFixedCellHeight(32);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> items, Object value, int index,
                                                          boolean selected, boolean focus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(items, value, index, selected, focus);
                label.setBorder(BorderFactory.createCompoundBorder(label.getBorder(),
                        BorderFactory.createEmptyBorder(0, 9, 0, 9)));
                return label;
            }
        });
    }

    static boolean confirm(Component owner, String title, String message, boolean destructive) {
        JTextArea text = new JTextArea(message, 5, 37);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBackground(PlannerStyle.PAGE);
        text.setForeground(PlannerStyle.INK);
        text.setFont(text.getFont().deriveFont(Font.PLAIN, 13f));
        text.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JButton accept = destructive ? delete("Delete") : primary("Keep Anyway");
        JButton cancel = neutral("Cancel");
        JOptionPane pane = new JOptionPane(PlannerStyle.scroll(text), JOptionPane.WARNING_MESSAGE,
                JOptionPane.YES_NO_OPTION, null, new Object[]{accept, cancel}, cancel);
        tintDialog(pane);
        accept.addActionListener(event -> pane.setValue(accept));
        cancel.addActionListener(event -> pane.setValue(cancel));
        JDialog dialog = pane.createDialog(owner, title);
        dialog.getRootPane().setDefaultButton(cancel);
        try {
            dialog.setVisible(true);
            return pane.getValue() == accept;
        } finally {
            dialog.dispose();
        }
    }

    private static void tintDialog(java.awt.Container container) {
        if (container instanceof javax.swing.JPanel || container instanceof JOptionPane) {
            container.setBackground(Color.WHITE);
        }
        for (Component child : container.getComponents()) {
            if (child instanceof java.awt.Container) {
                tintDialog((java.awt.Container) child);
            }
        }
    }

    private static void styleText(JTextField field) {
        field.setOpaque(false);
        field.setForeground(PlannerStyle.INK);
        field.setDisabledTextColor(DISABLED_INK);
        field.setCaretColor(PlannerStyle.GREEN);
        field.setSelectionColor(SOFT_GREEN);
        field.setSelectedTextColor(PlannerStyle.INK);
        field.setFont(field.getFont().deriveFont(Font.PLAIN, 13f));
    }

    private static JButton arrow(boolean up) {
        JButton button = new JButton(new Chevron(up));
        button.setUI(new BasicButtonUI());
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setPreferredSize(new Dimension(27, 16));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setFocusable(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        return button;
    }

    private static Color surface(Component component) {
        return component.isEnabled() ? Color.WHITE : DISABLED;
    }

    private static void focusRepaint(Component focusTarget, JComponent repaintTarget) {
        focusTarget.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                repaintTarget.repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                repaintTarget.repaint();
            }
        });
    }

    private static void paintShape(Graphics graphics, Component component, Color fill, Color line, boolean focused) {
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = component.getWidth();
        int height = component.getHeight();
        if (fill != null) {
            canvas.setColor(fill);
            canvas.fillRoundRect(0, 0, width, height, ARC, ARC);
        }
        if (line != null) {
            canvas.setColor(line);
            canvas.setStroke(new BasicStroke(focused ? 2f : 1f));
            canvas.drawRoundRect(1, 1, width - 3, height - 3, ARC, ARC);
        }
        canvas.dispose();
    }

    private static final class Outline extends AbstractBorder {
        private final int vertical;
        private final int horizontal;

        private Outline(int vertical, int horizontal) {
            this.vertical = vertical;
            this.horizontal = horizontal;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(vertical + 2, horizontal + 2, vertical + 2, horizontal + 2);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            boolean focus = owner == component || owner != null && SwingUtilities.isDescendingFrom(owner, component);
            paintShape(graphics, component, null, focus ? FOCUS : PlannerStyle.LINE, focus);
        }
    }

    private static final class ComboUi extends BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            return arrow(false);
        }

        @Override
        protected javax.swing.ComboBoxEditor createEditor() {
            return new BasicComboBoxEditor() {
                @Override
                protected JTextField createEditorComponent() {
                    JTextField field = new JTextField();
                    styleText(field);
                    field.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 2));
                    return field;
                }
            };
        }

        @Override
        protected ComboPopup createPopup() {
            return new BasicComboPopup(comboBox) {
                @Override
                protected JScrollPane createScroller() {
                    JScrollPane scroll = super.createScroller();
                    PlannerStyle.styleScrollPane(scroll, PlannerStyle.PAGE);
                    return scroll;
                }

                @Override
                protected void configurePopup() {
                    super.configurePopup();
                    setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PlannerStyle.LINE),
                            BorderFactory.createEmptyBorder(4, 4, 4, 4)));
                    setBackground(Color.WHITE);
                }
            };
        }

        @Override
        public void paintCurrentValueBackground(Graphics graphics, Rectangle bounds, boolean focus) {
            // The combo box paints the field surface.
        }
    }

    private static final class Chevron implements Icon {
        private final boolean up;

        private Chevron(boolean up) {
            this.up = up;
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 8;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            JButton button = (JButton) component;
            canvas.setColor(button.getModel().isRollover() ? PlannerStyle.GREEN : PlannerStyle.MUTED);
            canvas.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D path = new Path2D.Double();
            path.moveTo(x + 2, y + (up ? 6 : 2));
            path.lineTo(x + 6, y + (up ? 2 : 6));
            path.lineTo(x + 10, y + (up ? 6 : 2));
            canvas.draw(path);
            canvas.dispose();
        }
    }

    private static final class CheckIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 17;
        }

        @Override
        public int getIconHeight() {
            return 17;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            JCheckBox check = (JCheckBox) component;
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = check.isSelected() ? PlannerStyle.GREEN : Color.WHITE;
            if (!check.isEnabled()) {
                fill = DISABLED;
            } else if (!check.isSelected() && check.getModel().isRollover()) {
                fill = SOFT_GREEN;
            }
            canvas.setColor(fill);
            canvas.fillRoundRect(x + 1, y + 1, 15, 15, 5, 5);
            canvas.setColor(check.isFocusOwner() ? FOCUS : new Color(0x93ABA2));
            canvas.drawRoundRect(x + 1, y + 1, 14, 14, 5, 5);
            if (check.isSelected()) {
                canvas.setColor(check.isEnabled() ? Color.WHITE : DISABLED_INK);
                canvas.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                canvas.drawLine(x + 4, y + 8, x + 7, y + 11);
                canvas.drawLine(x + 7, y + 11, x + 12, y + 5);
            }
            canvas.dispose();
        }
    }
}
