package interface_adapter.activity;

import entity.Activity;
import entity.City;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Presentation state for the session's activity editor and list. */
public final class EventState {
    private final List<Item> items;
    private final Item editor;
    private final String message;
    private final boolean error;
    private final boolean changed;

    EventState(List<Item> items, Item editor, String message, boolean error, boolean changed) {
        this.items = List.copyOf(items);
        this.editor = editor;
        this.message = message;
        this.error = error;
        this.changed = changed;
    }

    /** Filters the session's presentation rows for the selected calendar day. */
    public List<Item> itemsFor(LocalDate date) {
        String day = date.getDayOfWeek().name().toLowerCase(Locale.ROOT);
        return items.stream()
                .filter(item -> item.date.equals(date.toString()) || item.days.contains(day))
                .collect(Collectors.toList());
    }

    /** Returns form values received from the edit use case. */
    public Item getEditor() {
        return editor;
    }

    /** Returns feedback for the last operation. */
    public String getMessage() {
        return message;
    }

    /** Indicates that the feedback describes an error. */
    public boolean isError() {
        return error;
    }

    /** Indicates that a successful write invalidated the generated schedule. */
    public boolean isChanged() {
        return changed;
    }

    /** A presentation row or input snapshot for an activity. */
    public static final class Item {
        public final String id;
        public final String name;
        public final String category;
        public final boolean fixed;
        public final int start;
        public final int end;
        public final int duration;
        public final String date;
        public final City city;
        public final List<String> days;

        /** Copies the form or output values for later rendering or confirmation. */
        public Item(String id, String name, String category, boolean fixed, int start, int end,
                    int duration, String date, City city, List<String> days) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.fixed = fixed;
            this.start = start;
            this.end = end;
            this.duration = duration;
            this.date = date;
            this.city = city;
            this.days = List.copyOf(days);
        }

        /** Returns a display label for the list. */
        @Override
        public String toString() {
            String timing = fixed ? String.format("%02d:00–%02d:00", start, end) : duration + " h · Flexible";
            String type = Activity.INDOOR.equals(category) ? "Indoor" : "Outdoor";
            String place = city == null ? "" : " · " + city.getDisplayName();
            return name + "   |   " + type + " · " + timing + (days.isEmpty() ? "" : " · Weekly") + place;
        }
    }
}
