package view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Shows the daily score as a labeled rounded meter. */
final class SuitabilityMeter extends JPanel {
    private static final int TRACK_WIDTH = 184;
    private static final int TRACK_HEIGHT = 8;
    private static final Color TRACK = new Color(0x39766B);

    private final JLabel label = PlannerStyle.label("", 12, Color.WHITE, true);
    private int value;

    SuitabilityMeter() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setAlignmentX(LEFT_ALIGNMENT);
        add(label);
        JComponent track = new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                canvas.setColor(TRACK);
                canvas.fillRoundRect(0, 0, getWidth(), TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);
                canvas.setColor(PlannerStyle.MINT);
                int fill = Math.round(getWidth() * value / 100.0f);
                canvas.fillRoundRect(0, 0, fill, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);
                canvas.dispose();
            }
        };
        track.setAlignmentX(LEFT_ALIGNMENT);
        Dimension size = new Dimension(TRACK_WIDTH, TRACK_HEIGHT);
        track.setPreferredSize(size);
        track.setMaximumSize(size);
        add(track);
    }

    void setScore(int score) {
        value = score;
        label.setText("Outdoor suitability  " + score + "/100");
        repaint();
    }
}
