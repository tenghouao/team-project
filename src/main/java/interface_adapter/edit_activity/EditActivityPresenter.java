package interface_adapter.edit_activity;

import interface_adapter.activity.EventState;
import interface_adapter.activity.EventViewModel;
import use_case.edit_activity.EditActivityOutputBoundary;
import use_case.edit_activity.EditActivityOutputData;

/** Translates EditActivity results into event presentation changes. */
public final class EditActivityPresenter implements EditActivityOutputBoundary {
    private final EventViewModel model;

    /** Connects this presenter to the shared event model. */
    public EditActivityPresenter(EventViewModel model) {
        this.model = model;
    }

    @Override
    public void prepareEditFormView(EditActivityOutputData output) {
        model.edit(toItem(output));
    }

    @Override
    public void prepareSuccessView(EditActivityOutputData output) {
        model.saved(toItem(output));
    }

    @Override
    public void prepareFailView(String message) {
        model.fail(message);
    }

    @Override
    public void prepareOverlapWarningView(String message) {
        model.overlap(message);
    }

    private EventState.Item toItem(EditActivityOutputData output) {
        return new EventState.Item(output.getActivityId(), output.getName(), output.getCategory(),
                output.isFixed(), output.getStartHour(), output.getEndHour(),
                output.getDurationHours(), output.getDate(), output.getCity(),
                output.getRecurringDays());
    }
}
