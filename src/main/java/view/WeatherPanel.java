package view;

import entity.City;
import entity.HourlyWeather;
import entity.WeatherData;
import interface_adapter.schedule.ScheduleState;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** City and date controls with weather data rendered from the schedule model. */
public final class WeatherPanel extends JPanel {
    private final JComboBox<City> city = PlannerControls.combo(City.values());
    private final JTextField date = PlannerControls.textField(LocalDate.now().toString(), 10);
    private final JCheckBox refresh = PlannerControls.checkBox("Refresh weather");
    private final JButton find = PlannerControls.primary("Find Weather");
    private final JLabel heading = PlannerStyle.label("", 15, Color.WHITE, true);
    private final JLabel status = PlannerStyle.label("Choose a city and date.", 13, Color.WHITE, false);
    private final JPanel cards = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 3));
    private final SuitabilityMeter score = new SuitabilityMeter();
    private final JTextArea weatherError = new JTextArea();
    private final JLabel daily = PlannerStyle.label("", 14, Color.WHITE, false);

    /** Builds the weather dashboard and forecast controls. */
    public WeatherPanel() {
        setLayout(new java.awt.BorderLayout());
        setOpaque(false);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        controls.setBackground(Color.WHITE);
        city.setEditable(false);
        city.setPreferredSize(new Dimension(145, PlannerControls.HEIGHT));
        city.getAccessibleContext().setAccessibleName("Forecast city");
        date.getAccessibleContext().setAccessibleName("Plan date (YYYY-MM-DD)");
        refresh.setOpaque(false);
        controls.add(new JLabel("City"));
        controls.add(city);
        controls.add(new JLabel("Date"));
        controls.add(date);
        controls.add(refresh);
        controls.add(find);
        JPanel header = new JPanel(new java.awt.BorderLayout());
        header.setBackground(Color.WHITE);
        JLabel brand = PlannerStyle.label("WeatherWise", 21, PlannerStyle.GREEN, true);
        brand.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 0));
        header.add(brand, java.awt.BorderLayout.WEST);
        header.add(controls, java.awt.BorderLayout.CENTER);
        add(header, java.awt.BorderLayout.NORTH);

        JPanel hero = PlannerStyle.column(PlannerStyle.DARK, 20);
        hero.add(PlannerStyle.label("Daily Planner", 36, Color.WHITE, true));
        hero.add(Box.createVerticalStrut(5));
        hero.add(heading);
        hero.add(daily);
        hero.add(Box.createVerticalStrut(5));
        hero.add(score);
        hero.add(Box.createVerticalStrut(8));
        cards.setBackground(PlannerStyle.DARK);
        JScrollPane scroll = PlannerStyle.scroll(cards, PlannerStyle.DARK);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setPreferredSize(new Dimension(720, 95));
        scroll.setAlignmentX(LEFT_ALIGNMENT);
        hero.add(scroll);
        hero.add(Box.createVerticalStrut(5));
        hero.add(status);
        weatherError.setFont(status.getFont());
        weatherError.setForeground(PlannerStyle.AMBER);
        weatherError.setEditable(false);
        weatherError.setOpaque(false);
        weatherError.setLineWrap(true);
        weatherError.setWrapStyleWord(true);
        weatherError.setAlignmentX(LEFT_ALIGNMENT);
        hero.add(weatherError);
        add(hero, java.awt.BorderLayout.CENTER);
        selectDay(LocalDate.now(), City.TORONTO);
    }

    void onFind(Runnable action) {
        find.addActionListener(event -> action.run());
    }

    void onCitySelected(Runnable action) {
        city.addActionListener(event -> action.run());
    }

    void onDateEntered(Runnable action) {
        date.addActionListener(event -> action.run());
    }

    City selectedCity() {
        return (City) city.getSelectedItem();
    }

    LocalDate selectedDate() {
        return LocalDate.parse(date.getText().trim());
    }

    boolean forceRefresh() {
        return refresh.isSelected();
    }

    void setBusy(boolean busy) {
        city.setEnabled(!busy);
        date.setEnabled(!busy);
        refresh.setEnabled(!busy);
        find.setEnabled(!busy);
    }

    void selectDay(LocalDate day, City selected) {
        String displayDate = day.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH));
        heading.setText(displayDate + "  ·  " + selected.getDisplayName());
        cards.removeAll();
        daily.setText(" ");
        score.setVisible(false);
        showWeatherError(null);
        cards.revalidate();
        cards.repaint();
    }

    void showWeather(ScheduleState state) {
        WeatherData weather = state.getWeatherData();
        if (weather == null) {
            return;
        }
        cards.removeAll();
        daily.setText(String.format(Locale.ENGLISH, "%s  ·  High %.1f °C  ·  Daily precipitation %.1f mm"
                        + "  ·  Max wind %.1f km/h",
                weather.getCondition(), weather.getTemperature(), weather.getPrecipitation(), weather.getWindSpeed()));
        score.setVisible(true);
        score.setScore(state.getSuitabilityScore());
        for (HourlyWeather hour : weather.getHourlyForecast()) {
            if (hour != null) {
                addCard(hour);
            }
        }
        String source = "Fresh forecast";
        if (state.isLoadedFromCache()) {
            source = "Saved forecast";
        } else if (state.isMemoryCachedForecast()) {
            source = "Cached forecast";
        }
        String recommendation = state.isSuitableForOutdoor() ? "Outdoor suitable" : "Indoor recommended";
        String hourlyStatus = cards.getComponentCount() == 0 ? "  ·  Hourly forecast unavailable"
                : "  ·  Hourly % is precipitation chance";
        status.setText(source + "  ·  " + recommendation + hourlyStatus);
        showWeatherError(state.getWeatherErrorMessage());
        cards.revalidate();
        cards.repaint();
    }

    void setStatus(String message) {
        status.setText(message);
    }

    void showWeatherError(String message) {
        weatherError.setText(message);
        weatherError.setVisible(message != null);
        revalidate();
    }

    private void addCard(HourlyWeather hour) {
        JPanel card = PlannerStyle.column(PlannerStyle.GREEN, 8);
        card.setPreferredSize(new Dimension(127, 76));
        JLabel time = PlannerStyle.label(hour.getFormattedHour(), 12, Color.WHITE, true);
        time.setIcon(new WeatherIcon(hour.getCondition()));
        card.add(time);
        String temperature = Double.isFinite(hour.getTemperature()) ? hour.getTemperature() + " °C" : "—";
        card.add(PlannerStyle.label(temperature + "  ·  " + hour.getPrecipitationProbability() + "%",
                13, Color.WHITE, true));
        card.add(PlannerStyle.label(hour.getCondition(), 11, Color.WHITE, false));
        card.setToolTipText(hour.getPrecipitationProbability() + "% chance of precipitation");
        cards.add(card);
    }
}
