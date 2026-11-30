package app;

import app.demo.DemoActivityStore;
import app.demo.DemoWeatherStore;
import data_access.OpenMeteoWeatherDao;
import entity.Activity;
import entity.City;
import interface_adapter.activity.EventState;
import interface_adapter.activity.EventViewModel;
import interface_adapter.create_activity.CreateActivityController;
import interface_adapter.create_activity.CreateActivityPresenter;
import interface_adapter.create_recurring_activity.CreateRecurringActivityController;
import interface_adapter.create_recurring_activity.CreateRecurringActivityPresenter;
import interface_adapter.delete_activity.DeleteActivityController;
import interface_adapter.delete_activity.DeleteActivityPresenter;
import interface_adapter.edit_activity.EditActivityController;
import interface_adapter.edit_activity.EditActivityPresenter;
import interface_adapter.schedule.ScheduleController;
import interface_adapter.schedule.SchedulePresenter;
import interface_adapter.schedule.ScheduleViewModel;
import use_case.create_activity.CreateActivityInteractor;
import use_case.create_recurring_activity.CreateRecurringActivityInteractor;
import use_case.delete_activity.DeleteActivityInteractor;
import use_case.edit_activity.EditActivityInteractor;
import use_case.schedule.ScheduleInteractor;
import use_case.schedule.ScheduleOutputBoundary;
import use_case.schedule.ScheduleOutputData;
import use_case.weather.WeatherApiDataAccessInterface;
import use_case.weather.WeatherInteractor;
import use_case.weather.WeatherOutputBoundary;
import use_case.weather.WeatherOutputData;
import use_case.weather.WeatherScoreCalculator;
import view.EventPanel;
import view.SchedulePanel;
import view.WeatherPanel;
import view.WeatherWiseFrame;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import javax.swing.SwingUtilities;

/** Launches the Swing UI with temporary stores and an optional live weather source. */
public final class WeatherWiseApp {
    private WeatherWiseApp() {
    }

    /**
     * Starts the application on the Swing event dispatch thread.
     *
     * @param args pass --live-weather to use real daily weather
     */
    public static void main(String[] args) {
        boolean live = Arrays.asList(args).contains("--live-weather");
        SwingUtilities.invokeLater(() -> open(live));
    }

    private static void open(boolean live) {
        DemoActivityStore activities = new DemoActivityStore();
        DemoWeatherStore weather = new DemoWeatherStore();
        EventViewModel eventModel = new EventViewModel();
        ScheduleViewModel scheduleModel = new ScheduleViewModel();
        SchedulePresenter schedulePresenter = new SchedulePresenter(scheduleModel);
        WeatherScoreCalculator calculator = new WeatherScoreCalculator();
        WeatherApiDataAccessInterface weatherSource = live ? new OpenMeteoWeatherDao() : weather;
        ScheduleController scheduleController = new ScheduleController(
                new WeatherInteractor(weatherSource, weather, weatherOutput(schedulePresenter), calculator),
                new ScheduleInteractor(activities, weather, scheduleOutput(schedulePresenter), calculator));

        CreateActivityController create = new CreateActivityController(
                new CreateActivityInteractor(activities, new CreateActivityPresenter(eventModel)));
        EditActivityController edit = new EditActivityController(
                new EditActivityInteractor(activities, new EditActivityPresenter(eventModel)));
        DeleteActivityController delete = new DeleteActivityController(
                new DeleteActivityInteractor(activities, new DeleteActivityPresenter(eventModel)));
        CreateRecurringActivityController repeat = new CreateRecurringActivityController(
                new CreateRecurringActivityInteractor(activities, new CreateRecurringActivityPresenter(eventModel)));
        EventPanel eventPanel = new EventPanel(eventModel, create, edit, delete, repeat);
        int[] sample = IntStream.range(0, 24).map(DemoWeatherStore::sampleTemperature).toArray();
        WeatherWiseFrame frame = new WeatherWiseFrame(new WeatherPanel(live, sample), eventPanel,
                new SchedulePanel(), scheduleController, scheduleModel, eventModel);
        addSampleActivities(create);
        frame.setVisible(true);
        frame.generateInitialSchedule();
    }

    private static void addSampleActivities(CreateActivityController create) {
        String day = LocalDate.now().toString();
        create.submit(new EventState.Item(null, "Team meeting", Activity.INDOOR, true,
                9, 10, 1, day, null, List.of()), false);
        create.submit(new EventState.Item(null, "Run in the park", Activity.OUTDOOR_SPORT, false,
                0, 0, 1, day, City.TORONTO, List.of()), false);
        create.submit(new EventState.Item(null, "Review lecture notes", Activity.INDOOR, false,
                0, 0, 1, day, null, List.of()), false);
    }

    private static WeatherOutputBoundary weatherOutput(SchedulePresenter presenter) {
        return new WeatherOutputBoundary() {
            @Override
            public void prepareSuccessView(WeatherOutputData output) {
                SwingUtilities.invokeLater(() -> presenter.prepareSuccessView(output));
            }

            @Override
            public void prepareFailView(String message) {
                SwingUtilities.invokeLater(() -> presenter.prepareWeatherFailure(message));
            }
        };
    }

    private static ScheduleOutputBoundary scheduleOutput(SchedulePresenter presenter) {
        return new ScheduleOutputBoundary() {
            @Override
            public void prepareSuccessView(ScheduleOutputData output) {
                SwingUtilities.invokeLater(() -> presenter.prepareSuccessView(output));
            }

            @Override
            public void prepareFailView(String message) {
                SwingUtilities.invokeLater(() -> presenter.prepareFailView(message));
            }
        };
    }
}
