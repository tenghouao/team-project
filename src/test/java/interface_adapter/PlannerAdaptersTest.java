package interface_adapter;

import entity.Activity;
import entity.City;
import entity.DailySchedule;
import entity.HourlyWeather;
import entity.WeatherData;
import interface_adapter.activity.ActivityListQuery;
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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.activity.InMemoryActivityDataAccess;
import use_case.create_activity.CreateActivityInteractor;
import use_case.create_recurring_activity.CreateRecurringActivityInteractor;
import use_case.delete_activity.DeleteActivityInteractor;
import use_case.edit_activity.EditActivityInteractor;
import use_case.schedule.ScheduleOutputData;
import use_case.weather.WeatherOutputData;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Exercises input and output adapters with in-memory dependencies. */
class PlannerAdaptersTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Test
    void ignoresLateActivityListFromPreviousDate() {
        List<Runnable> jobs = new ArrayList<>();
        EventState.Item row = new EventState.Item("id", "Monday activity", Activity.INDOOR,
                false, 0, 0, 1, MONDAY.toString(), null, List.of());
        EventViewModel model = new EventViewModel(date -> date.equals(MONDAY) ? List.of(row) : List.of(),
                jobs::add, Runnable::run);

        model.selectDate(MONDAY);
        model.selectDate(MONDAY.plusDays(1));
        Assertions.assertTrue(model.isLoading());
        jobs.get(1).run();
        jobs.get(0).run();

        Assertions.assertFalse(model.isLoading());
        Assertions.assertEquals(MONDAY.plusDays(1), model.getState().getSelectedDate());
        Assertions.assertTrue(model.getState().getItems().isEmpty());
    }

    @Test
    void loadsWeeksAndRefreshesAfterSaving() {
        InMemoryActivityDataAccess store = new InMemoryActivityDataAccess();
        Activity weekly = new Activity("Weekly", Activity.INDOOR, true, 8, 1, "", null);
        Assertions.assertTrue(store.saveRecurringActivity(weekly, List.of("monday", "wednesday")));
        EventViewModel model = new EventViewModel(new ActivityListQuery(store));
        final CreateActivityController controller = new CreateActivityController(
                new CreateActivityInteractor(store, new CreateActivityPresenter(model)));
        List<String> notifications = new ArrayList<>();
        model.addPropertyChangeListener(event -> notifications.add(event.getPropertyName()));

        model.selectDate(MONDAY);
        Assertions.assertEquals(weekly.getId(), model.getState().getItems().get(0).id);
        Assertions.assertEquals(List.of("monday", "wednesday"), model.getState().getItems().get(0).days);

        EventState.Item draft = new EventState.Item(null, "Meeting", Activity.INDOOR, true,
                8, 9, 1, MONDAY.toString(), City.OTTAWA, List.of());
        controller.submit(draft, false);
        Assertions.assertEquals(EventViewModel.OVERLAP, notifications.get(notifications.size() - 1));
        Assertions.assertEquals(1, model.getState().getItems().size());

        controller.submit(draft, true);
        Assertions.assertTrue(model.getState().isChanged());
        Assertions.assertEquals("Saved Meeting.", model.getState().getMessage());
        Assertions.assertEquals(City.OTTAWA, model.getState().getItems().get(0).city);
        Assertions.assertEquals(2, model.getState().getItems().size());

        model.selectDate(MONDAY.plusDays(1));
        Assertions.assertTrue(model.getState().getItems().isEmpty());
    }

    @Test
    void editsAndDeletesWeeklySeriesWithConfirmation() {
        InMemoryActivityDataAccess store = new InMemoryActivityDataAccess();
        EventViewModel model = new EventViewModel(new ActivityListQuery(store));
        CreateRecurringActivityController create = new CreateRecurringActivityController(
                new CreateRecurringActivityInteractor(store, new CreateRecurringActivityPresenter(model)));
        final EditActivityController edit = new EditActivityController(
                new EditActivityInteractor(store, new EditActivityPresenter(model)));
        final DeleteActivityController delete = new DeleteActivityController(
                new DeleteActivityInteractor(store, new DeleteActivityPresenter(model)));
        List<String> prompts = new ArrayList<>();
        model.addPropertyChangeListener(event -> {
            if (EventViewModel.DELETE.equals(event.getPropertyName())) {
                prompts.add((String) event.getNewValue());
            }
        });

        model.selectDate(MONDAY);
        create.submit(new EventState.Item(null, "Walk", Activity.OUTDOOR_LEISURE, false,
                0, 0, 1, "", null, List.of("monday", "wednesday")), false);
        String id = model.getState().getItems().get(0).id;
        edit.load(id);
        Assertions.assertEquals("Walk", model.getState().getEditor().name);

        edit.submit(new EventState.Item(id, "Evening walk", Activity.OUTDOOR_LEISURE, true,
                17, 18, 1, "", City.OTTAWA, List.of("monday", "wednesday")), false);
        Assertions.assertEquals("Evening walk", model.getState().getItems().get(0).name);

        delete.submit(id, false);
        Assertions.assertTrue(prompts.get(0).contains("Every occurrence"));
        Assertions.assertNotNull(store.getActivityById(id));
        delete.submit(id, true);
        Assertions.assertTrue(model.getState().getItems().isEmpty());
        model.selectDate(MONDAY.plusDays(2));
        Assertions.assertTrue(model.getState().getItems().isEmpty());

        store.failAllWrites();
        create.submit(new EventState.Item(null, "Walk", Activity.OUTDOOR_LEISURE, false,
                0, 0, 1, "", null, List.of("wednesday")), false);
        Assertions.assertTrue(model.getState().isError());
        Assertions.assertFalse(model.getState().isChanged());
    }

    @Test
    void mapsScheduleRequestsAndKeepsWeatherFailureAfterFallback() {
        List<String> requests = new ArrayList<>();
        ScheduleController controller = new ScheduleController(
                input -> requests.add(input.getCity() + "/" + input.getDate() + "/" + input.isForceRefresh()),
                input -> requests.add(input.getDayOfWeek()));
        controller.generateDailySchedule(City.OTTAWA, MONDAY.toString(), "monday", true);
        Assertions.assertEquals(List.of("Ottawa/2026-12-07/true", "monday"), requests);

        ScheduleViewModel model = new ScheduleViewModel();
        final SchedulePresenter presenter = new SchedulePresenter(model);
        List<String> events = new ArrayList<>();
        model.addPropertyChangeListener(event -> events.add(event.getPropertyName()));
        WeatherData forecast = new WeatherData(MONDAY.toString(), City.OTTAWA, 12, 0, 8, "Clear sky",
                List.of(new HourlyWeather(9, 10, 5, "Clear sky")));
        model.beginRequest(City.OTTAWA, MONDAY.toString());
        Assertions.assertTrue(model.getState().isLoading());
        presenter.prepareSuccessView(new WeatherOutputData(forecast, 80, true, true));
        Assertions.assertSame(forecast, model.getState().getWeatherData());
        Assertions.assertTrue(model.getState().isLoadedFromCache());
        Assertions.assertEquals(80, model.getState().getSuitabilityScore());

        presenter.prepareWeatherFailure("Weather unavailable");
        DailySchedule fallback = new DailySchedule(MONDAY.toString(), City.OTTAWA, List.of(), List.of());
        presenter.prepareSuccessView(new ScheduleOutputData(fallback, 0, false, false));
        Assertions.assertSame(fallback, model.getState().getDailySchedule());
        Assertions.assertEquals("Weather unavailable", model.getState().getWeatherErrorMessage());
        Assertions.assertNull(model.getState().getWeatherData());
        Assertions.assertNotNull(model.getState().getWarningMessage());

        presenter.prepareFailView("Schedule failed");
        model.finishRequest();
        Assertions.assertFalse(model.getState().isLoading());
        Assertions.assertEquals("Schedule failed", model.getState().getErrorMessage());
        Assertions.assertEquals(List.of(ScheduleViewModel.WEATHER_PROPERTY, ScheduleViewModel.WEATHER_ERROR_PROPERTY,
                ScheduleViewModel.SCHEDULE_PROPERTY, ScheduleViewModel.ERROR_PROPERTY), events);
    }
}
