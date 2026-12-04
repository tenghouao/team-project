package use_case.create_activity;

import entity.Activity;
import entity.City;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.activity.ActivityRules;
import use_case.activity.InMemoryActivityDataAccess;

import java.util.Collections;

/**
 * Unit tests for CreateActivityInteractor (Use Case 1) using an in-memory DAO and a capturing presenter.
 */
public class CreateActivityInteractorTest {

    private static final String DATE = "2026-12-04";

    /**
     * Verifies that a valid fixed event is saved and passed to the success view.
     */
    @Test
    public void testValidFixedEventIsSaved() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "Gym", Activity.INDOOR, true, 9, 11, 0, DATE, City.TORONTO, false));

        CreateActivityOutputData output = presenter.getOutputData();
        Assertions.assertNotNull(output);
        Assertions.assertNull(presenter.getErrorMessage());
        Assertions.assertEquals("Gym", output.getName());
        Assertions.assertEquals(9, output.getStartHour());
        Assertions.assertEquals(2, output.getDurationHours());
        Assertions.assertEquals(DATE, output.getDate());
        Assertions.assertEquals(City.TORONTO, output.getCity());
        Assertions.assertNotNull(dao.getActivityById(output.getActivityId()));
    }

    /**
     * Verifies that a flexible event keeps its duration and gets the flexible start hour.
     */
    @Test
    public void testFlexibleEventWithoutLocationIsSaved() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "Read", Activity.INDOOR, false, 0, 0, 2, DATE, null, false));

        Assertions.assertNotNull(presenter.getOutputData());
        Assertions.assertFalse(presenter.getOutputData().isFixed());
        Assertions.assertEquals(Activity.FLEXIBLE_START_HOUR, presenter.getOutputData().getStartHour());
        Assertions.assertEquals(2, presenter.getOutputData().getDurationHours());
        Assertions.assertNull(presenter.getOutputData().getCity());
    }

    /**
     * Verifies that every invalid detail is reported at once and nothing is saved (extension 3a).
     */
    @Test
    public void testInvalidDetailsAreAllReportedAndNothingIsSaved() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "", null, true, 12, 10, 0, "12/04/2026", null, false));

        Assertions.assertNull(presenter.getOutputData());
        Assertions.assertEquals("Name is required.\nPlease choose a category.\n"
                + "End time must be after the start time.\nDate must be in YYYY-MM-DD format.",
                presenter.getErrorMessage());
        Assertions.assertEquals(0, dao.size());
    }

    /**
     * Verifies that an overlapping fixed event triggers a warning and is not saved (extension 3b).
     */
    @Test
    public void testOverlapWithOneTimeEventTriggersWarning() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "Run", Activity.OUTDOOR_SPORT, true, 10, 12, 0, DATE, null, false));

        Assertions.assertEquals("This overlaps with: Gym (9:00-11:00).", presenter.getWarningMessage());
        Assertions.assertNull(presenter.getOutputData());
        Assertions.assertEquals(1, dao.size());
    }

    /**
     * Verifies that a recurring event on the same weekday also counts as an overlap.
     */
    @Test
    public void testOverlapWithRecurringRoutineTriggersWarning() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, "", null),
                Collections.singletonList(ActivityRules.dayOfWeekOf(DATE)));
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "Call", Activity.INDOOR, true, 7, 8, 0, DATE, null, false));

        Assertions.assertEquals("This overlaps with: Yoga (7:00-8:00).", presenter.getWarningMessage());
    }

    /**
     * Verifies that the user can keep an overlapping event after confirming it.
     */
    @Test
    public void testConfirmedOverlapIsSaved() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "Run", Activity.OUTDOOR_SPORT, true, 10, 12, 0, DATE, null, true));

        Assertions.assertNull(presenter.getWarningMessage());
        Assertions.assertNotNull(presenter.getOutputData());
        Assertions.assertEquals(2, dao.size());
    }

    /**
     * Verifies that flexible events are never checked for overlaps.
     */
    @Test
    public void testFlexibleEventIsNeverAnOverlap() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 0, 24, DATE, null));
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "Read", Activity.INDOOR, false, 0, 0, 1, DATE, null, false));

        Assertions.assertNull(presenter.getWarningMessage());
        Assertions.assertNotNull(presenter.getOutputData());
    }

    /**
     * Verifies that a failed save is reported to the user (extension 4a).
     */
    @Test
    public void testSaveFailureTriggersFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.failAllWrites();
        CapturingPresenter presenter = new CapturingPresenter();

        new CreateActivityInteractor(dao, presenter).execute(new CreateActivityInputData(
                "Gym", Activity.INDOOR, true, 9, 11, 0, DATE, null, false));

        Assertions.assertEquals("The event could not be created. Please try again.", presenter.getErrorMessage());
        Assertions.assertNull(presenter.getOutputData());
    }

    /**
     * Presenter stub that records whichever view the interactor prepared.
     */
    private static final class CapturingPresenter implements CreateActivityOutputBoundary {
        private CreateActivityOutputData outputData;
        private String errorMessage;
        private String warningMessage;

        @Override
        public void prepareSuccessView(CreateActivityOutputData data) {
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

        CreateActivityOutputData getOutputData() {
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
