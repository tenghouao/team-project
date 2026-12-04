package view;

import entity.Activity;
import entity.City;
import entity.DailySchedule;
import entity.HourlyWeather;
import entity.ScheduledActivity;
import entity.UnscheduledActivity;
import entity.WeatherData;
import interface_adapter.schedule.ScheduleState;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/** Verifies the forecast and timeline panels with fixture data on the event dispatch thread. */
class DashboardRenderingTest {
    @Test
    void rendersHourlyValuesAndResizesOnTheEventDispatchThread() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            WeatherPanel panel = new WeatherPanel();
            ScheduleState state = new ScheduleState();
            List<HourlyWeather> hours = IntStream.range(0, 24)
                    .mapToObj(hour -> new HourlyWeather(hour, 12.5, 65, "Rain showers"))
                    .collect(Collectors.toList());

            panel.selectDay(LocalDate.of(2026, 12, 7), City.OTTAWA);
            Assertions.assertFalse(find(panel, SuitabilityMeter.class).isVisible());
            state.setWeatherData(new WeatherData("2026-12-07", City.OTTAWA, 16, 7, 22, "Rain showers", hours));
            state.setSuitabilityScore(45);
            state.setLoadedFromCache(true);
            panel.showWeather(state);

            Assertions.assertTrue(labels(panel).contains("Outdoor suitability  45/100"));
            Assertions.assertTrue(labels(panel).contains("23:00"));
            Assertions.assertTrue(labels(panel).contains("12.5 °C  ·  65%"));
            Assertions.assertTrue(labels(panel).contains("Daily precipitation 7.0 mm"));
            Assertions.assertTrue(labels(panel).contains("Saved forecast"));

            for (int width : new int[]{900, 1200}) {
                panel.setSize(width, panel.getPreferredSize().height);
                layout(panel);
                JScrollPane scroll = find(panel, JScrollPane.class);
                Assertions.assertTrue(scroll.getHorizontalScrollBar().isVisible());
                BufferedImage image = new BufferedImage(width, panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics graphics = image.getGraphics();
                panel.paint(graphics);
                graphics.dispose();
            }

            state.setWeatherData(new WeatherData("2026-12-07", City.OTTAWA, 16, 7, 22, "Rain showers"));
            panel.showWeather(state);
            Assertions.assertTrue(labels(panel).contains("Hourly forecast unavailable"));
            Assertions.assertFalse(labels(panel).contains("23:00"));
        });
    }

    @Test
    void rendersScheduleCountsAndBackendReason() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SchedulePanel panel = new SchedulePanel();
            ScheduleState state = new ScheduleState();
            Activity meeting = new Activity("Meeting", Activity.INDOOR, true, 9, 1, "2026-12-07", City.OTTAWA);
            Activity conflict = new Activity("Conflict", Activity.INDOOR, true, 9, 1, "2026-12-07", null);
            String reason = "Time conflict with another fixed activity at 9:00.";
            state.setDailySchedule(new DailySchedule("2026-12-07", City.OTTAWA,
                    List.of(new ScheduledActivity(meeting, 9, 10)),
                    List.of(new UnscheduledActivity(conflict, reason))));
            state.setWarningMessage("Weather unavailable");
            panel.showSchedule(state);

            Assertions.assertTrue(labels(panel).contains("09:00–10:00"));
            Assertions.assertTrue(labels(panel).contains("Fixed time  ·  Indoor  ·  Ottawa"));
            String text = descendants(panel).filter(JTextArea.class::isInstance)
                    .map(JTextArea.class::cast).map(JTextArea::getText).collect(Collectors.joining("\n"));
            Assertions.assertTrue(text.contains("1 scheduled  ·  1 unscheduled"));
            Assertions.assertTrue(text.contains(reason));
        });
    }

    private static String labels(Container panel) {
        return descendants(panel).filter(JLabel.class::isInstance)
                .map(JLabel.class::cast).map(JLabel::getText).collect(Collectors.joining("\n"));
    }

    private static <T> T find(Container panel, Class<T> type) {
        return descendants(panel).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> descendants(Component component) {
        if (component instanceof Container) {
            Container container = (Container) component;
            return Stream.concat(Stream.of(component), Arrays.stream(container.getComponents())
                    .flatMap(DashboardRenderingTest::descendants));
        }
        return Stream.of(component);
    }

    private static void layout(Container panel) {
        panel.doLayout();
        for (Component component : panel.getComponents()) {
            if (component instanceof Container) {
                layout((Container) component);
            }
        }
    }
}
