package use_case.schedule;

import entity.Activity;
import entity.City;
import entity.DailySchedule;
import entity.RecurringRoutine;
import entity.ScheduledActivity;
import entity.UnscheduledActivity;
import entity.WeatherData;
import interface_adapter.schedule.SchedulePresenter;
import interface_adapter.schedule.ScheduleState;
import interface_adapter.schedule.ScheduleViewModel;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.weather.WeatherLocalDataAccessInterface;
import use_case.weather.WeatherScoreCalculator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Unit tests for ScheduleInteractor (Use Case 8) and its integration with SchedulePresenter
 * and ScheduleViewModel.
 */
public class ScheduleInteractorTest {

    /**
     * Verifies recurring and one-time activities are merged, scheduled around fixed blocks,
     * and sorted chronologically by start hour under good weather.
     */
    @Test
    public void testCombinesRoutineAndOneTimeEventsAndSortsChronologically() {
        Activity fixedLecture = new Activity(
                "CSC207 Lecture", Activity.INDOOR, true, 10, 2, "", City.TORONTO);
        Activity fixedMeeting = new Activity(
                "Team Standup", Activity.INDOOR, true, 14, 1, "2026-11-30", City.TORONTO);
        Activity flexOutdoor = new Activity(
                "Morning Run", Activity.OUTDOOR_SPORT, false,
                Activity.FLEXIBLE_START_HOUR, 1, "2026-11-30", City.TORONTO);
        Activity flexIndoor = new Activity(
                "Study Stats", Activity.INDOOR, false,
                Activity.FLEXIBLE_START_HOUR, 2, "", City.TORONTO);

        InMemoryEventDao eventDao = new InMemoryEventDao();
        eventDao.putRoutine(new RecurringRoutine("monday", Arrays.asList(fixedLecture, flexIndoor)));
        eventDao.putEvents("2026-11-30", Arrays.asList(fixedMeeting, flexOutdoor));

        InMemoryWeatherLocalDao weatherDao = new InMemoryWeatherLocalDao();
        weatherDao.saveWeather(
                new WeatherData("2026-11-30", City.TORONTO, 20.0, 0.0, 8.0, "Clear sky"));

        CapturingSchedulePresenter presenter = new CapturingSchedulePresenter();
        ScheduleInteractor interactor = new ScheduleInteractor(
                eventDao, weatherDao, presenter, new WeatherScoreCalculator());

        interactor.execute(new ScheduleInputData(City.TORONTO, "2026-11-30", "monday"));

        Assertions.assertNull(presenter.getErrorMessage());
        ScheduleOutputData output = presenter.getOutputData();
        Assertions.assertNotNull(output);
        Assertions.assertTrue(output.isWeatherAvailable());
        Assertions.assertTrue(output.isOutdoorAllowed());
        Assertions.assertEquals(100, output.getSuitabilityScore());

        DailySchedule schedule = output.getDailySchedule();
        List<ScheduledActivity> scheduled = schedule.getScheduledActivities();
        Assertions.assertEquals(4, scheduled.size());
        Assertions.assertTrue(schedule.getUnscheduledActivities().isEmpty());

        for (int i = 0; i < scheduled.size() - 1; i++) {
            Assertions.assertTrue(
                    scheduled.get(i).getStartHour() <= scheduled.get(i + 1).getStartHour());
        }
    }

    /**
     * Verifies overlapping fixed activities do not abort schedule generation; the second
     * conflicting activity is placed in UnscheduledActivity with the conflict hour explained.
     */
    @Test
    public void testOverlappingFixedActivityRoutedToUnscheduledList() {
        Activity firstFixed = new Activity(
                "Lecture", Activity.INDOOR, true, 10, 2, "2026-11-30", City.TORONTO);
        Activity secondFixed = new Activity(
                "Dentist", Activity.INDOOR, true, 11, 1, "2026-11-30", City.TORONTO);
        Activity flexStudy = new Activity(
                "Homework", Activity.INDOOR, false,
                Activity.FLEXIBLE_START_HOUR, 1, "2026-11-30", City.TORONTO);

        InMemoryEventDao eventDao = new InMemoryEventDao();
        eventDao.putEvents("2026-11-30", Arrays.asList(firstFixed, secondFixed, flexStudy));

        InMemoryWeatherLocalDao weatherDao = new InMemoryWeatherLocalDao();
        weatherDao.saveWeather(
                new WeatherData("2026-11-30", City.TORONTO, 20.0, 0.0, 5.0, "Clear sky"));

        CapturingSchedulePresenter presenter = new CapturingSchedulePresenter();
        ScheduleInteractor interactor = new ScheduleInteractor(
                eventDao, weatherDao, presenter, new WeatherScoreCalculator());

        interactor.execute(new ScheduleInputData(City.TORONTO, "2026-11-30", "monday"));

        Assertions.assertNull(presenter.getErrorMessage());
        DailySchedule schedule = presenter.getOutputData().getDailySchedule();
        Assertions.assertEquals(2, schedule.getScheduledActivities().size());
        Assertions.assertEquals(1, schedule.getUnscheduledActivities().size());

        UnscheduledActivity unscheduled = schedule.getUnscheduledActivities().get(0);
        Assertions.assertEquals("Dentist", unscheduled.getActivity().getName());
        Assertions.assertTrue(unscheduled.getReason().contains("11:00"));
    }

    /**
     * Verifies that bad weather skips flexible outdoor activities while scheduling indoor ones.
     */
    @Test
    public void testBadWeatherSkipsFlexibleOutdoorActivity() {
        Activity outdoorRun = new Activity(
                "Park Jog", Activity.OUTDOOR_SPORT, false,
                Activity.FLEXIBLE_START_HOUR, 1, "2026-11-30", City.TORONTO);
        Activity indoorGym = new Activity(
                "Read Book", Activity.INDOOR, false,
                Activity.FLEXIBLE_START_HOUR, 2, "2026-11-30", City.TORONTO);

        InMemoryEventDao eventDao = new InMemoryEventDao();
        eventDao.putEvents("2026-11-30", Arrays.asList(outdoorRun, indoorGym));

        InMemoryWeatherLocalDao weatherDao = new InMemoryWeatherLocalDao();
        weatherDao.saveWeather(
                new WeatherData("2026-11-30", City.TORONTO, 4.2, 1.8, 21.5, "Rain"));

        CapturingSchedulePresenter presenter = new CapturingSchedulePresenter();
        ScheduleInteractor interactor = new ScheduleInteractor(
                eventDao, weatherDao, presenter, new WeatherScoreCalculator());

        interactor.execute(new ScheduleInputData(City.TORONTO, "2026-11-30", "monday"));

        ScheduleOutputData output = presenter.getOutputData();
        Assertions.assertFalse(output.isOutdoorAllowed());
        Assertions.assertEquals(45, output.getSuitabilityScore());

        DailySchedule schedule = output.getDailySchedule();
        Assertions.assertEquals(1, schedule.getScheduledActivities().size());
        Assertions.assertEquals("Read Book", schedule.getScheduledActivities().get(0).getActivity().getName());
        Assertions.assertEquals(1, schedule.getUnscheduledActivities().size());
        Assertions.assertTrue(schedule.getUnscheduledActivities().get(0).getReason().contains("45/100"));
    }

    /**
     * Verifies missing weather falls back to indoor-only safe mode and notifies observing Views
     * via SchedulePresenter and ScheduleViewModel with a warning message.
     */
    @Test
    public void testMissingWeatherTriggersIndoorSafeFallbackAndPresenterWarning() {
        Activity outdoorWalk = new Activity(
                "Lake Walk", Activity.OUTDOOR_LEISURE, false,
                Activity.FLEXIBLE_START_HOUR, 1, "2026-11-30", City.TORONTO);
        Activity indoorCode = new Activity(
                "Coding Lab", Activity.INDOOR, false,
                Activity.FLEXIBLE_START_HOUR, 2, "2026-11-30", City.TORONTO);

        InMemoryEventDao eventDao = new InMemoryEventDao();
        eventDao.putEvents("2026-11-30", Arrays.asList(outdoorWalk, indoorCode));
        InMemoryWeatherLocalDao emptyWeatherDao = new InMemoryWeatherLocalDao();

        ScheduleViewModel viewModel = new ScheduleViewModel();
        List<String> firedProperties = new ArrayList<>();
        viewModel.addPropertyChangeListener(evt -> firedProperties.add(evt.getPropertyName()));

        SchedulePresenter presenter = new SchedulePresenter(viewModel);
        ScheduleInteractor interactor = new ScheduleInteractor(
                eventDao, emptyWeatherDao, presenter, new WeatherScoreCalculator());

        interactor.execute(new ScheduleInputData(City.TORONTO, "2026-11-30", "monday"));

        Assertions.assertEquals(
                Collections.singletonList(ScheduleViewModel.SCHEDULE_PROPERTY), firedProperties);

        ScheduleState state = viewModel.getState();
        Assertions.assertFalse(state.isWeatherAvailable());
        Assertions.assertFalse(state.isSuitableForOutdoor());
        Assertions.assertNotNull(state.getWarningMessage());
        Assertions.assertTrue(state.getWarningMessage().contains("indoor-only safe mode"));
        Assertions.assertEquals(1, state.getDailySchedule().getScheduledActivities().size());
        Assertions.assertEquals(1, state.getDailySchedule().getUnscheduledActivities().size());
    }

    /**
     * Verifies a flexible activity that cannot fit into any contiguous free slot between
     * 8:00 and 22:00 is placed in UnscheduledActivity.
     */
    @Test
    public void testNoContiguousSlotRoutesFlexibleActivityToUnscheduled() {
        Activity allDayFixed = new Activity(
                "All Day Workshop", Activity.INDOOR, true, 8, 13, "2026-11-30", City.TORONTO);
        Activity twoHourFlex = new Activity(
                "Long Study", Activity.INDOOR, false,
                Activity.FLEXIBLE_START_HOUR, 2, "2026-11-30", City.TORONTO);

        InMemoryEventDao eventDao = new InMemoryEventDao();
        eventDao.putEvents("2026-11-30", Arrays.asList(allDayFixed, twoHourFlex));

        InMemoryWeatherLocalDao weatherDao = new InMemoryWeatherLocalDao();
        weatherDao.saveWeather(
                new WeatherData("2026-11-30", City.TORONTO, 20.0, 0.0, 5.0, "Clear sky"));

        CapturingSchedulePresenter presenter = new CapturingSchedulePresenter();
        ScheduleInteractor interactor = new ScheduleInteractor(
                eventDao, weatherDao, presenter, new WeatherScoreCalculator());

        interactor.execute(new ScheduleInputData(City.TORONTO, "2026-11-30", "monday"));

        DailySchedule schedule = presenter.getOutputData().getDailySchedule();
        Assertions.assertEquals(1, schedule.getScheduledActivities().size());
        Assertions.assertEquals(1, schedule.getUnscheduledActivities().size());
        Assertions.assertTrue(
                schedule.getUnscheduledActivities().get(0).getReason().contains("No contiguous 2-hour"));
    }

    /**
     * Verifies null inputs, missing activities, and invalid fixed hour ranges trigger prepareFailView.
     */
    @Test
    public void testInvalidInputsEmptyActivitiesAndInvalidFixedTimeTriggerFailView() {
        InMemoryEventDao eventDao = new InMemoryEventDao();
        InMemoryWeatherLocalDao weatherDao = new InMemoryWeatherLocalDao();
        CapturingSchedulePresenter presenter = new CapturingSchedulePresenter();
        ScheduleInteractor interactor = new ScheduleInteractor(
                eventDao, weatherDao, presenter, new WeatherScoreCalculator());

        interactor.execute(null);
        Assertions.assertEquals("Schedule request cannot be null.", presenter.getErrorMessage());

        interactor.execute(new ScheduleInputData(City.TORONTO, "", "monday"));
        Assertions.assertTrue(presenter.getErrorMessage().contains("are required"));

        interactor.execute(new ScheduleInputData(City.TORONTO, "2026-11-30", "monday"));
        Assertions.assertTrue(presenter.getErrorMessage().contains("No recurring routine or one-time events"));

        Activity invalidFixed = new Activity(
                "Midnight Overflow", Activity.INDOOR, true, 23, 3, "2026-11-30", City.TORONTO);
        eventDao.putEvents("2026-11-30", Collections.singletonList(invalidFixed));
        interactor.execute(new ScheduleInputData(City.TORONTO, "2026-11-30", "monday"));
        Assertions.assertTrue(presenter.getErrorMessage().contains("Invalid fixed time range"));
    }

    private static final class InMemoryEventDao implements EventDataAccessInterface {
        private final Map<String, RecurringRoutine> routines = new HashMap<>();
        private final Map<String, List<Activity>> oneTimeEvents = new HashMap<>();

        private void putRoutine(RecurringRoutine routine) {
            routines.put(routine.getDayOfWeek(), routine);
        }

        private void putEvents(String date, List<Activity> activities) {
            oneTimeEvents.put(date, new ArrayList<>(activities));
        }

        @Override
        public RecurringRoutine getRoutineByDay(String dayOfWeek) {
            return routines.get(dayOfWeek);
        }

        @Override
        public List<Activity> getEventsByDate(String date) {
            return oneTimeEvents.getOrDefault(date, Collections.emptyList());
        }
    }

    private static final class InMemoryWeatherLocalDao implements WeatherLocalDataAccessInterface {
        private final Map<String, WeatherData> store = new HashMap<>();

        @Override
        public WeatherData getSavedWeather(City city, String date) {
            return store.get(city.name() + "_" + date);
        }

        @Override
        public void saveWeather(WeatherData weatherData) {
            store.put(weatherData.getCity().name() + "_" + weatherData.getDate(), weatherData);
        }
    }

    private static final class CapturingSchedulePresenter implements ScheduleOutputBoundary {
        private ScheduleOutputData outputData;
        private String errorMessage;

        @Override
        public void prepareSuccessView(ScheduleOutputData data) {
            this.outputData = data;
            this.errorMessage = null;
        }

        @Override
        public void prepareFailView(String error) {
            this.outputData = null;
            this.errorMessage = error;
        }

        private ScheduleOutputData getOutputData() {
            return outputData;
        }

        private String getErrorMessage() {
            return errorMessage;
        }
    }
}