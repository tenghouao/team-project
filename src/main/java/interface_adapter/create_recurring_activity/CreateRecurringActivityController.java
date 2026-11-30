package interface_adapter.create_recurring_activity;

import interface_adapter.activity.EventState;
import use_case.create_recurring_activity.CreateRecurringActivityInputBoundary;
import use_case.create_recurring_activity.CreateRecurringActivityInputData;

/** Converts UI actions to CreateRecurringActivity requests. */
public final class CreateRecurringActivityController {
    private final CreateRecurringActivityInputBoundary input;

    /** Connects this controller to its use case. */
    public CreateRecurringActivityController(CreateRecurringActivityInputBoundary input) {
        this.input = input;
    }

    /** Submits a request with the user's confirmation choice. */
    public void submit(EventState.Item item, boolean confirmed) {
        input.execute(new CreateRecurringActivityInputData(item.name, item.category, item.fixed,
                item.start, item.end, item.duration, item.days, item.city, confirmed));
    }
}
