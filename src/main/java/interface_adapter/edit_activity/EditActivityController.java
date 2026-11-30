package interface_adapter.edit_activity;

import interface_adapter.activity.EventState;
import use_case.edit_activity.EditActivityInputBoundary;
import use_case.edit_activity.EditActivityInputData;

/** Converts UI actions to EditActivity requests. */
public final class EditActivityController {
    private final EditActivityInputBoundary input;

    /** Connects this controller to its use case. */
    public EditActivityController(EditActivityInputBoundary input) {
        this.input = input;
    }

    /** Loads the selected activity for editing. */
    public void load(String id) {
        input.loadActivity(id);
    }

    /** Submits a request with the user's confirmation choice. */
    public void submit(EventState.Item item, boolean confirmed) {
        input.execute(new EditActivityInputData(item.id, item.name, item.category, item.fixed,
                item.start, item.end, item.duration, item.date, item.days, item.city, confirmed));
    }
}
