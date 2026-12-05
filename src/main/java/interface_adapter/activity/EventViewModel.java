package interface_adapter.activity;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Function;

/** Publishes event presentation snapshots and confirmation requests. */
public final class EventViewModel {
    public static final String STATE = "state";
    public static final String OVERLAP = "overlap";
    public static final String DELETE = "delete";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private final Function<LocalDate, List<EventState.Item>> query;
    private final Executor background;
    private final Executor presentation;
    private long loadVersion;
    private boolean loading;
    private EventState state = new EventState(LocalDate.now(), List.of(), null, "", false, false);

    /** Connects the editor model to the date-based activity query. */
    public EventViewModel(Function<LocalDate, List<EventState.Item>> query) {
        this(query, Runnable::run, Runnable::run);
    }

    /** Connects the activity query to its worker and presentation executors. */
    public EventViewModel(Function<LocalDate, List<EventState.Item>> query, Executor background,
                          Executor presentation) {
        this.query = query;
        this.background = background;
        this.presentation = presentation;
    }

    /** Loads the selected date, including the first selection at startup. */
    public void selectDate(LocalDate date) {
        load(date, "", false);
    }

    /** Dismisses the editor and its feedback. */
    public void cancelEdit() {
        publish(null, "", false, false);
    }

    /** Indicates that the list for the current selection is being read. */
    public boolean isLoading() {
        return loading;
    }

    /** Returns the latest presentation state. */
    public EventState getState() {
        return state;
    }

    /** Registers a view listener. */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    /** Updates the presentation list after a successful use case. */
    public void saved(EventState.Item item) {
        publish(null, "Saved " + item.name + ".", false, true);
    }

    /** Removes a deleted activity from the presentation list. */
    public void deleted(String name) {
        publish(null, "Deleted " + name + ".", false, true);
    }

    /** Shows an edit form populated by the edit interactor. */
    public void edit(EventState.Item item) {
        publish(item, "", false, false);
    }

    /** Shows use case feedback without discarding the form. */
    public void fail(String message) {
        publish(state.getEditor(), message, true, false);
    }

    /** Asks the view to confirm an overlap. */
    public void overlap(String message) {
        changes.firePropertyChange(OVERLAP, null, message);
    }

    /** Asks the view to confirm deletion of the returned activity. */
    public void confirmDelete(String id, String message) {
        changes.firePropertyChange(DELETE, id, message);
    }

    private void publish(EventState.Item editor, String message, boolean error, boolean changed) {
        LocalDate date = state.getSelectedDate();
        if (changed) {
            load(date, message, true);
        } else {
            replaceState(new EventState(date, state.getItems(), editor, message, error, false));
        }
    }

    private void load(LocalDate date, String message, boolean changed) {
        long version = ++loadVersion;
        List<EventState.Item> previous = date.equals(state.getSelectedDate()) ? state.getItems() : List.of();
        loading = true;
        replaceState(new EventState(date, previous, null, message, false, changed));
        background.execute(() -> {
            List<EventState.Item> items;
            try {
                items = query.apply(date);
            } catch (RuntimeException exception) {
                presentation.execute(() -> finishLoad(version, date, previous,
                        message + (message.isEmpty() ? "" : " ") + "Unable to read activities.", true, changed));
                return;
            }
            presentation.execute(() -> finishLoad(version, date, items, message, false, changed));
        });
    }

    private void finishLoad(long version, LocalDate date, List<EventState.Item> items,
                            String message, boolean error, boolean changed) {
        if (loadVersion == version) {
            loading = false;
            replaceState(new EventState(date, items, null, message, error, changed));
        }
    }

    private void replaceState(EventState next) {
        EventState previous = state;
        state = next;
        changes.firePropertyChange(STATE, previous, state);
    }
}
