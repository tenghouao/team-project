package use_case.create_recurring_activity;

import entity.Activity;
import entity.City;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.activity.InMemoryActivityDataAccess;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;

/**
 * Unit tests for CreateRecurringActivityInteractor (Use Case 4)
 * using an in-memory DAO and a capturing presenter.
 */
public class CreateRecurringActivityInteractorTest {

    /**
     * Verifies that a valid recurring event is saved once, with an empty date and normalized days.
     */
    @Test
    public void testValidRecurringEventIsSavedOnNormalizedDays() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateRecurringActivityInteractor(dao, presenter).execute(new CreateRecurringActivityInputData(
                "Yoga", Activity.INDOOR, true, 7, 8, 0,
                Arrays.asList("Friday", "monday", "FRIDAY"), City.MONTREAL, false));

        CreateRecurringActivityOutputData output = presenter.getOutputData();
        Assertions.assertNotNull(output);
        Assertions.assertEquals(Arrays.asList("monday", "friday"), output.getDaysOfWeek());
        Assertions.assertEquals(1, output.getDurationHours());
        Assertions.assertEquals(City.MONTREAL, output.getCity());
        Assertions.assertEquals("", dao.getActivityById(output.getActivityId()).getDate());
        Assertions.assertEquals(Arrays.asList("monday", "friday"), dao.getRecurringDays(output.getActivityId()));
        Assertions.assertEquals(1, dao.size());
    }

    /**
     * Verifies that missing or unknown days and invalid details are all reported (extension 4a).
     */
    @Test
    public void testInvalidDaysAndDetailsTriggerFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        CapturingPresenter noDays = new CapturingPresenter();
        CapturingPresenter badDay = new CapturingPresenter();
        CapturingPresenter badEverything = new CapturingPresenter();

        new CreateRecurringActivityInteractor(dao, noDays).execute(new CreateRecurringActivityInputData(
                "Yoga", Activity.INDOOR, true, 7, 8, 0, Collections.emptyList(), null, false));
        new CreateRecurringActivityInteractor(dao, badDay).execute(new CreateRecurringActivityInputData(
                "Yoga", Activity.INDOOR, true, 7, 8, 0, Collections.singletonList("Funday"), null, false));
        new CreateRecurringActivityInteractor(dao, badEverything).execute(new CreateRecurringActivityInputData(
                "", Activity.INDOOR, true, 9, 8, 0, null, null, false));

        Assertions.assertEquals("Please choose at least one day of the week.", noDays.getErrorMessage());
        Assertions.assertEquals("Unknown day of the week: Funday.", badDay.getErrorMessage());
        Assertions.assertEquals("Name is required.\nEnd time must be after the start time.\n"
                + "Please choose at least one day of the week.", badEverything.getErrorMessage());
        Assertions.assertEquals(0, dao.size());
    }

    /**
     * Verifies that the warning lists weekly clashes and upcoming dated clashes (extension 4b).
     */
    @Test
    public void testOverlapWarningListsDaysAndDates() {
        LocalDate nextFriday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.FRIDAY));
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("swim", "Swim", Activity.INDOOR, true, 8, 1, "", null),
                Collections.singletonList("friday"));
        dao.addOneTime(new Activity("dentist", "Dentist", Activity.INDOOR, true, 8, 1,
                nextFriday.toString(), null));
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateRecurringActivityInteractor(dao, presenter).execute(new CreateRecurringActivityInputData(
                "Yoga", Activity.INDOOR, true, 8, 9, 0, Arrays.asList("Monday", "Friday"), null, false));

        Assertions.assertEquals("Every Friday: This overlaps with: Swim (8:00-9:00).\n"
                + nextFriday + " (Friday): This overlaps with: Dentist (8:00-9:00).", presenter.getWarningMessage());
        Assertions.assertNull(presenter.getOutputData());
        Assertions.assertEquals(2, dao.size());
    }

    /**
     * Verifies that past one-time events are not conflicts, and that confirming saves an overlap.
     */
    @Test
    public void testPastEventsIgnoredAndConfirmedOverlapSaved() {
        LocalDate lastFriday = LocalDate.now().with(TemporalAdjusters.previous(DayOfWeek.FRIDAY));
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("past", "Past", Activity.INDOOR, true, 8, 1, lastFriday.toString(), null));
        dao.addRecurring(new Activity("swim", "Swim", Activity.INDOOR, true, 8, 1, "", null),
                Collections.singletonList("friday"));
        CapturingPresenter pastOnly = new CapturingPresenter();
        CapturingPresenter confirmed = new CapturingPresenter();

        new CreateRecurringActivityInteractor(dao, pastOnly).execute(new CreateRecurringActivityInputData(
                "Run", Activity.OUTDOOR_SPORT, true, 8, 9, 0, Collections.singletonList("friday"), null, false));
        new CreateRecurringActivityInteractor(dao, confirmed).execute(new CreateRecurringActivityInputData(
                "Run", Activity.OUTDOOR_SPORT, true, 8, 9, 0, Collections.singletonList("friday"), null, true));

        Assertions.assertEquals("Every Friday: This overlaps with: Swim (8:00-9:00).", pastOnly.getWarningMessage());
        Assertions.assertNotNull(confirmed.getOutputData());
    }

    /**
     * Verifies that a flexible recurring event is never an overlap.
     */
    @Test
    public void testFlexibleRecurringEventIsNeverAnOverlap() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("swim", "Swim", Activity.INDOOR, true, 0, 24, "", null),
                Collections.singletonList("sunday"));
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateRecurringActivityInteractor(dao, presenter).execute(new CreateRecurringActivityInputData(
                "Walk", Activity.OUTDOOR_LEISURE, false, 0, 0, 1, Collections.singletonList("Sunday"), null, false));

        Assertions.assertNull(presenter.getWarningMessage());
        Assertions.assertEquals(Activity.FLEXIBLE_START_HOUR, presenter.getOutputData().getStartHour());
    }

    /**
     * Verifies that a failed save is reported to the user (extension 5a).
     */
    @Test
    public void testSaveFailureTriggersFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.failAllWrites();
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateRecurringActivityInteractor(dao, presenter).execute(new CreateRecurringActivityInputData(
                "Yoga", Activity.INDOOR, true, 7, 8, 0, Collections.singletonList("monday"), null, false));

        Assertions.assertEquals("The recurring event could not be created. Please try again.",
                presenter.getErrorMessage());
    }

    /**
     * Presenter stub that records whichever view the interactor prepared.
     */
    private static final class CapturingPresenter implements CreateRecurringActivityOutputBoundary {
        private CreateRecurringActivityOutputData outputData;
        private String errorMessage;
        private String warningMessage;

        @Override
        public void prepareSuccessView(CreateRecurringActivityOutputData data) {
            this.outputData = data;
        }

        @Override
        public void prepareFailView(String message) {
            this.errorMessage = message;
        }

        @Override
        public void prepareOverlapWarningView(String message) {
            this.warningMessage = message;
        }

        CreateRecurringActivityOutputData getOutputData() {
            return outputData;
        }

        String getErrorMessage() {
            return errorMessage;
        }

        String getWarningMessage() {
            return warningMessage;
        }
    }
}
