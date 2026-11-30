package interface_adapter.delete_activity;

import interface_adapter.activity.EventViewModel;
import use_case.delete_activity.DeleteActivityOutputBoundary;
import use_case.delete_activity.DeleteActivityOutputData;

/** Translates DeleteActivity results into event presentation changes. */
public final class DeleteActivityPresenter implements DeleteActivityOutputBoundary {
    private final EventViewModel model;

    /** Connects this presenter to the shared event model. */
    public DeleteActivityPresenter(EventViewModel model) {
        this.model = model;
    }

    @Override
    public void prepareSuccessView(DeleteActivityOutputData output) {
        model.deleted(output.getActivityId(), output.getName());
    }

    @Override
    public void prepareFailView(String message) {
        model.fail(message);
    }

    @Override
    public void prepareConfirmationView(DeleteActivityOutputData output, String message) {
        model.confirmDelete(output.getActivityId(), message);
    }
}
