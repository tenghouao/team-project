package interface_adapter.create_recurring_activity;

import interface_adapter.activity.EventState;
import interface_adapter.activity.EventViewModel;
import use_case.create_recurring_activity.CreateRecurringActivityOutputBoundary;
import use_case.create_recurring_activity.CreateRecurringActivityOutputData;

/** Translates CreateRecurringActivity results into event presentation changes. */
public final class CreateRecurringActivityPresenter implements CreateRecurringActivityOutputBoundary {
    private final EventViewModel model;

    /** Connects this presenter to the shared event model. */
    public CreateRecurringActivityPresenter(EventViewModel model) {
        this.model = model;
    }

    @Override
    public void prepareSuccessView(CreateRecurringActivityOutputData output) {
        model.saved(new EventState.Item(output.getActivityId(), output.getName(), output.getCategory(),
                output.isFixed(), output.getStartHour(), output.getStartHour() + output.getDurationHours(),
                output.getDurationHours(), "", output.getCity(),
                output.getDaysOfWeek()));
    }

    @Override
    public void prepareFailView(String message) {
        model.fail(message);
    }

    @Override
    public void prepareOverlapWarningView(String message) {
        model.overlap(message);
    }
}
