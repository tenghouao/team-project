package use_case.edit_activity;

import entity.Activity;
import entity.City;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.activity.InMemoryActivityDataAccess;

import java.util.Arrays;
import java.util.Collections;

/**
 * Unit tests for EditActivityInteractor (Use Case 2) using an in-memory DAO and a capturing presenter.
 */
public class EditActivityInteractorTest {

    private static final String DATE = "2026-12-04";

    /**
     * Verifies that loading a one-time event pre-fills the form with its details and end hour.
     */
    @Test
    public void testLoadOneTimeActivityFillsEditForm() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, City.OTTAWA));
        CapturingPresenter presenter = new CapturingPresenter();

        new EditActivityInteractor(dao, presenter).loadActivity("gym");

        EditActivityOutputData form = presenter.getFormData();
        Assertions.assertNotNull(form);
        Assertions.assertEquals("Gym", form.getName());
        Assertions.assertEquals(11, form.getEndHour());
        Assertions.assertEquals(DATE, form.getDate());
        Assertions.assertEquals(City.OTTAWA, form.getCity());
        Assertions.assertFalse(form.isRecurring());
    }

    /**
     * Verifies that loading a recurring event includes the days it repeats on (extension 2a).
     */
    @Test
    public void testLoadRecurringActivityIncludesDays() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, "", null),
                Arrays.asList("monday", "wednesday"));
        CapturingPresenter presenter = new CapturingPresenter();

        new EditActivityInteractor(dao, presenter).loadActivity("yoga");

        Assertions.assertTrue(presenter.getFormData().isRecurring());
        Assertions.assertEquals(Arrays.asList("monday", "wednesday"), presenter.getFormData().getRecurringDays());
    }

    /**
     * Verifies the messages for a missing ID and for an event that no longer exists.
     */
    @Test
    public void testMissingOrUnknownActivityTriggersFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        CapturingPresenter blank = new CapturingPresenter();
        CapturingPresenter unknown = new CapturingPresenter();

        new EditActivityInteractor(dao, blank).loadActivity(" ");
        new EditActivityInteractor(dao, unknown).execute(new EditActivityInputData(
                "nope", "Gym", Activity.INDOOR, true, 9, 10, 0, DATE, null, null, false));

        Assertions.assertEquals("No event is selected.", blank.getErrorMessage());
        Assertions.assertEquals("This event no longer exists.", unknown.getErrorMessage());
    }

    /**
     * Verifies that moving an event over its own old time is not an overlap, and keeps its ID.
     */
    @Test
    public void testMovingEventDoesNotOverlapItself() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        CapturingPresenter presenter = new CapturingPresenter();

        new EditActivityInteractor(dao, presenter).execute(new EditActivityInputData(
                "gym", "Gym", Activity.INDOOR, true, 10, 12, 0, DATE, null, null, false));

        Assertions.assertNull(presenter.getWarningMessage());
        Assertions.assertEquals("gym", presenter.getOutputData().getActivityId());
        Assertions.assertEquals(10, dao.getActivityById("gym").getFixedStartHour());
    }

    /**
     * Verifies that overlapping another event triggers a warning, and confirming saves it (extension 4b).
     */
    @Test
    public void testOverlapWithOtherEventWarnsUntilConfirmed() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        dao.addOneTime(new Activity("run", "Run", Activity.OUTDOOR_SPORT, true, 12, 1, DATE, null));
        CapturingPresenter warned = new CapturingPresenter();
        CapturingPresenter confirmed = new CapturingPresenter();

        new EditActivityInteractor(dao, warned).execute(new EditActivityInputData(
                "gym", "Gym", Activity.INDOOR, true, 11, 13, 0, DATE, null, null, false));
        new EditActivityInteractor(dao, confirmed).execute(new EditActivityInputData(
                "gym", "Gym", Activity.INDOOR, true, 11, 13, 0, DATE, null, null, true));

        Assertions.assertEquals("This overlaps with: Run (12:00-13:00).", warned.getWarningMessage());
        Assertions.assertNull(warned.getOutputData());
        Assertions.assertNotNull(confirmed.getOutputData());
        Assertions.assertEquals(11, dao.getActivityById("gym").getFixedStartHour());
    }

    /**
     * Verifies that a recurring event is updated on normalized days and keeps an empty date.
     */
    @Test
    public void testRecurringEditUpdatesDays() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, "", null),
                Collections.singletonList("monday"));
        CapturingPresenter presenter = new CapturingPresenter();

        new EditActivityInteractor(dao, presenter).execute(new EditActivityInputData(
                "yoga", "Yoga", Activity.INDOOR, true, 7, 8, 0, DATE,
                Arrays.asList("Friday", "MONDAY"), null, false));

        Assertions.assertNotNull(presenter.getOutputData());
        Assertions.assertEquals("", presenter.getOutputData().getDate());
        Assertions.assertEquals(Arrays.asList("monday", "friday"), dao.getRecurringDays("yoga"));
    }

    /**
     * Verifies that a recurring edit warns about clashes on its selected days.
     */
    @Test
    public void testRecurringEditOverlapListsDay() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, "", null),
                Collections.singletonList("monday"));
        dao.addRecurring(new Activity("swim", "Swim", Activity.INDOOR, true, 8, 1, "", null),
                Collections.singletonList("friday"));
        CapturingPresenter presenter = new CapturingPresenter();

        new EditActivityInteractor(dao, presenter).execute(new EditActivityInputData(
                "yoga", "Yoga", Activity.INDOOR, true, 8, 9, 0, "",
                Arrays.asList("monday", "friday"), null, false));

        Assertions.assertEquals("Every Friday: This overlaps with: Swim (8:00-9:00).", presenter.getWarningMessage());
    }

    /**
     * Verifies the "when" check: recurring events need days, one-time events need a valid date.
     */
    @Test
    public void testMissingDaysOrInvalidDateTriggersFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, "", null),
                Collections.singletonList("monday"));
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        CapturingPresenter noDays = new CapturingPresenter();
        CapturingPresenter badDate = new CapturingPresenter();

        new EditActivityInteractor(dao, noDays).execute(new EditActivityInputData(
                "yoga", "Yoga", Activity.INDOOR, true, 7, 8, 0, "", Collections.emptyList(), null, false));
        new EditActivityInteractor(dao, badDate).execute(new EditActivityInputData(
                "gym", "Gym", Activity.INDOOR, true, 9, 11, 0, "tomorrow", null, null, false));

        Assertions.assertEquals("Please choose at least one day of the week.", noDays.getErrorMessage());
        Assertions.assertEquals("Date must be in YYYY-MM-DD format.", badDate.getErrorMessage());
    }

    /**
     * Verifies that a failed update is reported to the user (extension 5a).
     */
    @Test
    public void testUpdateFailureTriggersFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        dao.failAllWrites();
        CapturingPresenter presenter = new CapturingPresenter();

        new EditActivityInteractor(dao, presenter).execute(new EditActivityInputData(
                "gym", "Gym", Activity.INDOOR, true, 10, 12, 0, DATE, null, null, false));

        Assertions.assertEquals("The event could not be updated. Please try again.", presenter.getErrorMessage());
    }

    /**
     * Presenter stub that records whichever view the interactor prepared.
     */
    private static final class CapturingPresenter implements EditActivityOutputBoundary {
        private EditActivityOutputData formData;
        private EditActivityOutputData outputData;
        private String errorMessage;
        private String warningMessage;

        @Override
        public void prepareEditFormView(EditActivityOutputData data) {
            this.formData = data;
        }

        @Override
        public void prepareSuccessView(EditActivityOutputData data) {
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

        EditActivityOutputData getFormData() {
            return formData;
        }

        EditActivityOutputData getOutputData() {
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
