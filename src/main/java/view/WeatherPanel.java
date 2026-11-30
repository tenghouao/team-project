package view;

import entity.City;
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
    private final boolean live;
    private final int[] sampleTemperatures;

    /** Builds the weather panel for the selected data source. */
    public WeatherPanel(boolean live, int[] sampleTemperatures) {
        this.live = live;
        this.sampleTemperatures = sampleTemperatures.clone();
        setLayout(new java.awt.BorderLayout());
        setOpaque(false);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        controls.setBackground(Color.WHITE);
        city.setEditable(true);
        city.setPreferredSize(new Dimension(145, PlannerControls.HEIGHT));
        city.getAccessibleContext().setAccessibleName("Search for a supported city");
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
        JLabel brand = PlannerStyle.label("☀ WeatherWise", 21, PlannerStyle.GREEN, true);
        brand.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 0));
        header.add(brand, java.awt.BorderLayout.WEST);
        header.add(controls, java.awt.BorderLayout.CENTER);
        add(header, java.awt.BorderLayout.NORTH);

        JPanel hero = PlannerStyle.column(PlannerStyle.DARK, 20);
        hero.add(PlannerStyle.label("Daily Planner", 36, Color.WHITE, true));
        hero.add(Box.createVerticalStrut(5));
        hero.add(heading);
        hero.add(Box.createVerticalStrut(8));
        cards.setBackground(PlannerStyle.DARK);
        JScrollPane scroll = PlannerStyle.scroll(cards, PlannerStyle.DARK);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setPreferredSize(new Dimension(720, 103));
        scroll.setAlignmentX(LEFT_ALIGNMENT);
        hero.add(scroll);
        hero.add(Box.createVerticalStrut(5));
        hero.add(status);
        add(hero, java.awt.BorderLayout.CENTER);
        selectDay(LocalDate.now(), City.TORONTO);
    }

    void onFind(Runnable action) {
        find.addActionListener(event -> action.run());
    }

    void onDateEntered(Runnable action) {
        date.addActionListener(event -> action.run());
    }

    City selectedCity() {
        Object input = city.getEditor().getItem();
        return City.fromString(input == null ? "" : input.toString());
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
        status.setText(live ? "Live forecast · Daily metrics only" : "Sample weather · For demonstration");
        cards.revalidate();
        cards.repaint();
    }

    void showWeather(ScheduleState state) {
        WeatherData weather = state.getWeatherData();
        if (weather == null) {
            return;
        }
        cards.removeAll();
        if (live) {
            addCard("Daily high", weather.getTemperature() + " °C", weather.getCondition());
            addCard("Precipitation", weather.getPrecipitation() + " mm", "Daily total");
            addCard("Wind", weather.getWindSpeed() + " km/h", "Daily maximum");
        } else {
            for (int hour = 0; hour < sampleTemperatures.length; hour++) {
                addCard(String.format("%02d:00", hour), "☀  " + sampleTemperatures[hour] + " °C", "Clear · sample");
            }
        }
        String source;
        if (live) {
            source = state.isLoadedFromCache() ? "Cached live forecast" : "Live forecast";
        } else {
            source = "Sample weather · Synthetic hourly cards";
        }
        status.setText(source + "  |  Daily suitability " + state.getSuitabilityScore() + "/100  ·  "
                + (state.isSuitableForOutdoor() ? "Outdoor suitable" : "Indoor recommended"));
        cards.revalidate();
        cards.repaint();
    }

    void setStatus(String message) {
        status.setText(message);
    }

    private void addCard(String title, String value, String subtitle) {
        JPanel card = PlannerStyle.column(PlannerStyle.GREEN, 8);
        card.setPreferredSize(new Dimension(112, 73));
        card.add(PlannerStyle.label(title, 12, Color.WHITE, true));
        card.add(PlannerStyle.label(value, 16, Color.WHITE, true));
        card.add(PlannerStyle.label(subtitle, 11, Color.WHITE, false));
        cards.add(card);
    }
}
