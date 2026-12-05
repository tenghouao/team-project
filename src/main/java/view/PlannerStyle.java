package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.Scrollable;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;

final class PlannerStyle {
    static final Color INK = new Color(0x182D2E);
    static final Color GREEN = new Color(0x126450);
    static final Color DARK = new Color(0x18594F);
    static final Color PAGE = new Color(0xF0F5F3);
    static final Color MINT = new Color(0xE8F6ED);
    static final Color MUTED = new Color(0x506762);
    static final Color LINE = new Color(0xDCE7E2);
    static final Color AMBER = new Color(0xFFF4D9);

    private PlannerStyle() {
    }

    static JPanel column(Color color, int padding) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                canvas.setColor(color);
                canvas.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                canvas.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        return panel;
    }

    static JLabel label(String text, int size, Color color, boolean bold) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(label.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    static JScrollPane scroll(JComponent content) {
        return scroll(content, PAGE);
    }

    static JScrollPane scroll(JComponent content, Color trackColor) {
        JScrollPane scroll = new JScrollPane(content);
        styleScrollPane(scroll, trackColor);
        return scroll;
    }

    static void styleScrollPane(JScrollPane scroll, Color trackColor) {
        scroll.setBorder(BorderFactory.createEmptyBorder());
        styleBar(scroll.getVerticalScrollBar(), trackColor, 16);
        styleBar(scroll.getHorizontalScrollBar(), trackColor, 24);
    }

    static JScrollPane verticalScroll(JComponent content) {
        JScrollPane scroll = scroll(new WidthTrackingPanel(content));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    static void styleDivider(JSplitPane splitPane) {
        splitPane.setUI(new BasicSplitPaneUI() {
            @Override
            public BasicSplitPaneDivider createDefaultDivider() {
                return new BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics graphics) {
                        graphics.setColor(PAGE);
                        graphics.fillRect(0, 0, getWidth(), getHeight());
                        graphics.setColor(LINE);
                        graphics.fillRect(getWidth() / 2, 8, 1, Math.max(0, getHeight() - 16));
                    }
                };
            }
        });
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        splitPane.setDividerSize(12);
    }

    private static void styleBar(JScrollBar bar, Color trackColor, int step) {
        if (bar == null) {
            return;
        }
        bar.setUI(new SlimScrollBarUi(trackColor));
        bar.setBorder(BorderFactory.createEmptyBorder());
        bar.setUnitIncrement(step);
    }

    private static final class SlimScrollBarUi extends BasicScrollBarUI {
        private static final int WIDTH = 8;
        private static final int MIN_THUMB_LENGTH = 20;
        private static final Color THUMB = new Color(0x7DA498);
        private static final Color THUMB_HOVER = new Color(0x628E80);
        private final Color trackColor;

        private SlimScrollBarUi(Color trackColor) {
            this.trackColor = trackColor;
        }

        @Override
        public Dimension getPreferredSize(JComponent component) {
            return new Dimension(WIDTH, WIDTH);
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return scrollbar.getOrientation() == JScrollBar.VERTICAL
                    ? new Dimension(WIDTH, MIN_THUMB_LENGTH)
                    : new Dimension(MIN_THUMB_LENGTH, WIDTH);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return hiddenButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return hiddenButton();
        }

        private JButton hiddenButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension());
            button.setVisible(false);
            button.setFocusable(false);
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
            graphics.setColor(trackColor);
            graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
            if (bounds.isEmpty() || !component.isEnabled()) {
                return;
            }
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(isThumbRollover() || isDragging ? THUMB_HOVER : THUMB);
            canvas.fillRoundRect(bounds.x + 1, bounds.y + 1, bounds.width - 2, bounds.height - 2, 6, 6);
            canvas.dispose();
        }
    }

    private static final class WidthTrackingPanel extends JPanel implements Scrollable {
        private WidthTrackingPanel(JComponent content) {
            super(new BorderLayout());
            setOpaque(false);
            add(content, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(16, visible.height - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
