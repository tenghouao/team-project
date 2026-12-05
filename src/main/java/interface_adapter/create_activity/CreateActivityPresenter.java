package interface_adapter.create_activity;

import interface_adapter.activity.EventState;
import interface_adapter.activity.EventViewModel;
import use_case.create_activity.CreateActivityOutputBoundary;
import use_case.create_activity.CreateActivityOutputData;

import java.util.List;

/** Translates CreateActivity results into event presentation changes. */
public final class CreateActivityPresenter implements CreateActivityOutputBoundary {
    private final EventViewModel model;

    /** Connects this presenter to the shared event model. */
    public CreateActivityPresenter(EventViewModel model) {
        this.model = model;
    }

    @Override
    public void prepareSuccessView(CreateActivityOutputData output) {
        model.saved(new EventState.Item(output.getActivityId(), output.getName(), output.getCategory(),
                output.isFixed(), output.getStartHour(), output.getStartHour() + output.getDurationHours(),
                output.getDurationHours(), output.getDate(), output.getCity(),
                List.of()));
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
