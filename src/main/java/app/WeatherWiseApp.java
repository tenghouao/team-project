package app;

import data_access.ActivityDataAccess;
import data_access.OpenMeteoWeatherDao;
import data_access.WeatherLocalDataAccess;
import interface_adapter.activity.ActivityListQuery;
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
import use_case.weather.WeatherInputBoundary;
import use_case.weather.WeatherScoreCalculator;
import view.EventPanel;
import view.SchedulePanel;
import view.WeatherPanel;
import view.WeatherWiseFrame;

import java.util.concurrent.ForkJoinPool;
import javax.swing.SwingUtilities;

/** Launches the Swing UI with production JSON storage and Open-Meteo forecasts. */
public final class WeatherWiseApp {
    private WeatherWiseApp() {
    }

    /**
     * Starts the application on the Swing event dispatch thread.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(WeatherWiseApp::open);
    }

    private static void open() {
        ActivityDataAccess activities = new ActivityDataAccess();
        WeatherLocalDataAccess weather = new WeatherLocalDataAccess();
        EventViewModel eventModel = new EventViewModel(new ActivityListQuery(activities),
                ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
        ScheduleViewModel scheduleModel = new ScheduleViewModel();
        SchedulePresenter schedulePresenter = new SchedulePresenter(scheduleModel);
        WeatherScoreCalculator calculator = new WeatherScoreCalculator();
        WeatherInputBoundary weatherRequest = new WeatherRequest(new OpenMeteoWeatherDao(), weather,
                calculator, schedulePresenter, SwingUtilities::invokeLater);
        ScheduleController scheduleController = new ScheduleController(
                weatherRequest,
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
        WeatherWiseFrame frame = new WeatherWiseFrame(new WeatherPanel(), eventPanel,
                new SchedulePanel(), scheduleController, scheduleModel, eventModel);
        frame.setVisible(true);
        frame.generateInitialSchedule();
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
