package interface_adapter.activity;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Publishes event presentation snapshots and confirmation requests. */
public final class EventViewModel {
    public static final String STATE = "state";
    public static final String OVERLAP = "overlap";
    public static final String DELETE = "delete";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private final Map<String, EventState.Item> items = new LinkedHashMap<>();
    private EventState state = new EventState(List.of(), null, "", false, false);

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
        items.put(item.id, item);
        publish(null, "Saved " + item.name + ".", false, true);
    }

    /** Removes a deleted activity from the presentation list. */
    public void deleted(String id, String name) {
        items.remove(id);
        publish(null, "Deleted " + name + ".", false, true);
    }

    /** Shows an edit form populated by the edit interactor. */
    public void edit(EventState.Item item) {
        publish(item, "", false, false);
    }

    /** Shows use case feedback without discarding the form. */
    public void fail(String message) {
        publish(null, message, true, false);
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
        EventState previous = state;
        state = new EventState(List.copyOf(items.values()), editor, message, error, changed);
        changes.firePropertyChange(STATE, previous, state);
    }
}
