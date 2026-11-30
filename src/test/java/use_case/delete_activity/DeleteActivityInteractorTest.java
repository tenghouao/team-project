package use_case.delete_activity;

import entity.Activity;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.activity.InMemoryActivityDataAccess;

import java.util.Arrays;

/**
 * Unit tests for DeleteActivityInteractor (Use Case 3) using an in-memory DAO and a capturing presenter.
 */
public class DeleteActivityInteractorTest {

    private static final String DATE = "2026-12-04";

    /**
     * Verifies that an unconfirmed delete only asks for confirmation and keeps the event (Step 2).
     */
    @Test
    public void testUnconfirmedDeleteAsksForConfirmation() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        CapturingPresenter presenter = new CapturingPresenter();

        new DeleteActivityInteractor(dao, presenter).execute(new DeleteActivityInputData("gym", false));

        Assertions.assertEquals("Delete \"Gym\"?", presenter.getConfirmationMessage());
        Assertions.assertFalse(presenter.getConfirmationData().isRecurring());
        Assertions.assertNull(presenter.getOutputData());
        Assertions.assertNotNull(dao.getActivityById("gym"));
    }

    /**
     * Verifies that deleting a recurring event warns that every occurrence is deleted (extension 2a).
     */
    @Test
    public void testRecurringDeleteWarnsAboutEveryOccurrence() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, "", null),
                Arrays.asList("monday", "wednesday"));
        CapturingPresenter presenter = new CapturingPresenter();

        new DeleteActivityInteractor(dao, presenter).execute(new DeleteActivityInputData("yoga", false));

        Assertions.assertEquals("Delete \"Yoga\"? Every occurrence of this event (monday, wednesday) "
                + "will be deleted.", presenter.getConfirmationMessage());
    }

    /**
     * Verifies that a confirmed delete removes the event and reports success.
     */
    @Test
    public void testConfirmedDeleteRemovesEvent() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, "", null),
                Arrays.asList("monday", "wednesday"));
        CapturingPresenter presenter = new CapturingPresenter();

        new DeleteActivityInteractor(dao, presenter).execute(new DeleteActivityInputData("yoga", true));

        Assertions.assertNotNull(presenter.getOutputData());
        Assertions.assertEquals("Yoga", presenter.getOutputData().getName());
        Assertions.assertEquals(Arrays.asList("monday", "wednesday"), presenter.getOutputData().getRecurringDays());
        Assertions.assertNull(dao.getActivityById("yoga"));
        Assertions.assertTrue(dao.getRoutineByDay("monday").getActivities().isEmpty());
    }

    /**
     * Verifies the messages for no selection and for an event that no longer exists.
     */
    @Test
    public void testMissingOrUnknownActivityTriggersFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        CapturingPresenter blank = new CapturingPresenter();
        CapturingPresenter unknown = new CapturingPresenter();

        new DeleteActivityInteractor(dao, blank).execute(new DeleteActivityInputData(null, true));
        new DeleteActivityInteractor(dao, unknown).execute(new DeleteActivityInputData("gym", true));

        Assertions.assertEquals("No event is selected.", blank.getErrorMessage());
        Assertions.assertEquals("This event no longer exists.", unknown.getErrorMessage());
    }

    /**
     * Verifies that a failed delete is reported to the user (extension 4a).
     */
    @Test
    public void testDeleteFailureTriggersFailView() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        dao.failAllWrites();
        CapturingPresenter presenter = new CapturingPresenter();

        new DeleteActivityInteractor(dao, presenter).execute(new DeleteActivityInputData("gym", true));

        Assertions.assertEquals("The event could not be deleted. Please try again.", presenter.getErrorMessage());
        Assertions.assertNotNull(dao.getActivityById("gym"));
    }

    /**
     * Presenter stub that records whichever view the interactor prepared.
     */
    private static final class CapturingPresenter implements DeleteActivityOutputBoundary {
        private DeleteActivityOutputData outputData;
        private DeleteActivityOutputData confirmationData;
        private String confirmationMessage;
        private String errorMessage;

        @Override
        public void prepareSuccessView(DeleteActivityOutputData data) {
            this.outputData = data;
        }

        @Override
        public void prepareFailView(String message) {
            this.errorMessage = message;
        }

        @Override
        public void prepareConfirmationView(DeleteActivityOutputData data, String message) {
            this.confirmationData = data;
            this.confirmationMessage = message;
        }

        DeleteActivityOutputData getOutputData() {
            return outputData;
        }

        DeleteActivityOutputData getConfirmationData() {
            return confirmationData;
        }

        String getConfirmationMessage() {
            return confirmationMessage;
        }

        String getErrorMessage() {
            return errorMessage;
        }
    }
}
