package interface_adapter.create_activity;

import interface_adapter.activity.EventState;
import use_case.create_activity.CreateActivityInputBoundary;
import use_case.create_activity.CreateActivityInputData;

/** Converts UI actions to CreateActivity requests. */
public final class CreateActivityController {
    private final CreateActivityInputBoundary input;

    /** Connects this controller to its use case. */
    public CreateActivityController(CreateActivityInputBoundary input) {
        this.input = input;
    }

    /** Submits a request with the user's confirmation choice. */
    public void submit(EventState.Item item, boolean confirmed) {
        input.execute(new CreateActivityInputData(item.name, item.category, item.fixed,
                item.start, item.end, item.duration, item.date, item.city, confirmed));
    }
}
