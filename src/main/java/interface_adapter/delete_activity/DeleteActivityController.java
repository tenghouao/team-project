package interface_adapter.delete_activity;

import use_case.delete_activity.DeleteActivityInputBoundary;
import use_case.delete_activity.DeleteActivityInputData;

/** Converts UI actions to DeleteActivity requests. */
public final class DeleteActivityController {
    private final DeleteActivityInputBoundary input;

    /** Connects this controller to its use case. */
    public DeleteActivityController(DeleteActivityInputBoundary input) {
        this.input = input;
    }

    /** Submits a request with the user's confirmation choice. */
    public void submit(String id, boolean confirmed) {
        input.execute(new DeleteActivityInputData(id, confirmed));
    }
}
