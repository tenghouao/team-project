package view;

import entity.City;
import interface_adapter.activity.EventViewModel;
import interface_adapter.schedule.ScheduleController;
import interface_adapter.schedule.ScheduleState;
import interface_adapter.schedule.ScheduleViewModel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingWorker;

/** Wires Swing actions and keeps weather and schedule work off the event dispatch thread. */
public final class WeatherWiseFrame extends JFrame {
    private final WeatherPanel weather;
    private final EventPanel events;
    private final SchedulePanel schedule;
    private final ScheduleController controller;
    private final ScheduleViewModel scheduleModel;
    private LocalDate date = LocalDate.now();

    /** Assembles the three panels and connects the schedule observers. */
    public WeatherWiseFrame(WeatherPanel weather, EventPanel events, SchedulePanel schedule,
                            ScheduleController controller, ScheduleViewModel scheduleModel,
                            EventViewModel eventModel) {
        super("WeatherWise · Daily Planner");
        this.weather = weather;
        this.events = events;
        this.schedule = schedule;
        this.controller = controller;
        this.scheduleModel = scheduleModel;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(PlannerStyle.PAGE);
        page.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        page.add(weather, BorderLayout.NORTH);
        JSplitPane columns = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, events, schedule);
        columns.setResizeWeight(0.26);
        PlannerStyle.styleDivider(columns);
        columns.setContinuousLayout(true);
        columns.setBackground(PlannerStyle.PAGE);
        page.add(columns, BorderLayout.CENTER);
        setContentPane(page);
        setMinimumSize(new Dimension(900, 730));
        setSize(1210, 880);
        columns.setDividerLocation(462);
        setLocationRelativeTo(null);

        weather.onFind(() -> submit(false));
        weather.onCitySelected(() -> submit(false));
        weather.onDateEntered(() -> submit(false));
        schedule.onGenerate(() -> submit(true));
        schedule.reset(date, "Generate a schedule to see suggested times and unscheduled tasks.");
        scheduleModel.addPropertyChangeListener(event -> {
            String property = event.getPropertyName();
            ScheduleState state = scheduleModel.getState();
            if (ScheduleViewModel.WEATHER_PROPERTY.equals(property)) {
                weather.showWeather(state);
            } else if (ScheduleViewModel.SCHEDULE_PROPERTY.equals(property)) {
                schedule.showSchedule(state);
            } else if (ScheduleViewModel.WEATHER_ERROR_PROPERTY.equals(property)) {
                weather.setStatus("Weather unavailable");
                weather.showWeatherError(state.getWeatherErrorMessage());
            } else if (ScheduleViewModel.ERROR_PROPERTY.equals(property)) {
                schedule.reset(date, state.getErrorMessage());
            }
        });
        eventModel.addPropertyChangeListener(event -> {
            if (EventViewModel.STATE.equals(event.getPropertyName()) && eventModel.getState().isChanged()) {
                schedule.reset(date, "Tasks updated. Generate the schedule again.");
            }
        });
    }

    /** Generates the initial schedule for the current selection. */
    public void generateInitialSchedule() {
        submit(true);
    }

    private void submit(boolean generate) {
        if (scheduleModel.getState().isLoading()) {
            return;
        }
        City city = weather.selectedCity();
        if (city == null) {
            weather.setStatus("Choose a supported forecast city.");
            return;
        }
        try {
            date = weather.selectedDate();
        } catch (DateTimeParseException exception) {
            weather.setStatus("Enter a date as YYYY-MM-DD.");
            return;
        }
        LocalDate requested = date;
        final boolean refresh = weather.forceRefresh();
        final String weekday = requested.getDayOfWeek().name().toLowerCase(Locale.ROOT);
        events.selectDay(requested);
        scheduleModel.beginRequest(city, requested.toString());
        weather.selectDay(requested, city);
        weather.setStatus("Loading weather…");
        schedule.reset(requested, generate ? "Generating schedule…" : "Generate a schedule for this selection.");
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                if (generate) {
                    controller.generateDailySchedule(city, requested.toString(), weekday, refresh);
                } else {
                    controller.checkWeather(city, requested.toString(), refresh);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    weather.setStatus("The request was interrupted.");
                } catch (ExecutionException exception) {
                    weather.setStatus("The request failed. Please try again.");
                    if (generate) {
                        schedule.reset(requested, "Schedule unavailable.");
                    }
                } finally {
                    scheduleModel.finishRequest();
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        weather.setBusy(busy);
        schedule.setBusy(busy);
        events.setBusy(busy);
    }
}
