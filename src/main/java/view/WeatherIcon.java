package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/** Draws compact weather condition icons consistently across Swing platforms. */
final class WeatherIcon implements Icon {
    private static final int SIZE = 18;
    private final String condition;

    WeatherIcon(String condition) {
        this.condition = condition;
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D pen = (Graphics2D) graphics.create(x, y, SIZE, SIZE);
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        pen.setColor(Color.WHITE);
        switch (condition) {
            case "Clear sky":
                drawSun(pen);
                break;
            case "Partly cloudy":
                pen.drawOval(1, 1, 8, 8);
                drawCloud(pen);
                break;
            case "Cloudy":
                drawCloud(pen);
                break;
            case "Foggy":
                pen.drawLine(2, 6, 15, 6);
                pen.drawLine(4, 9, 17, 9);
                pen.drawLine(2, 12, 15, 12);
                break;
            case "Rain":
            case "Rain showers":
                drawCloud(pen);
                pen.drawLine(7, 13, 5, 16);
                pen.drawLine(12, 13, 10, 16);
                break;
            case "Snow":
                drawCloud(pen);
                pen.fillOval(5, 14, 2, 2);
                pen.fillOval(9, 15, 2, 2);
                pen.fillOval(13, 14, 2, 2);
                break;
            case "Thunderstorm":
                drawCloud(pen);
                pen.drawPolyline(new int[]{10, 8, 12, 9}, new int[]{10, 14, 14, 17}, 4);
                break;
            default:
                pen.drawString("?", 6, 13);
        }
        pen.dispose();
    }

    private void drawSun(Graphics2D pen) {
        pen.drawOval(5, 5, 8, 8);
        pen.drawLine(9, 1, 9, 3);
        pen.drawLine(9, 15, 9, 17);
        pen.drawLine(1, 9, 3, 9);
        pen.drawLine(15, 9, 17, 9);
    }

    private void drawCloud(Graphics2D pen) {
        pen.fillOval(3, 6, 7, 6);
        pen.fillOval(7, 3, 8, 9);
        pen.fillOval(12, 6, 5, 6);
        pen.fillRect(6, 8, 8, 4);
    }
}
