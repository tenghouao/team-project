package interface_adapter.activity;

import entity.Activity;
import entity.RecurringRoutine;
import use_case.activity.ActivityDataAccessInterface;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/** Loads a day of activities using the existing one-time and weekly routine read contracts. */
public final class ActivityListQuery implements Function<LocalDate, List<EventState.Item>> {
    private final ActivityDataAccessInterface activities;

    /** Connects the query to the shared activity store. */
    public ActivityListQuery(ActivityDataAccessInterface activities) {
        this.activities = activities;
    }

    @Override
    public List<EventState.Item> apply(LocalDate date) {
        Map<String, EventState.Item> items = new LinkedHashMap<>();
        for (Activity activity : activities.getEventsByDate(date.toString())) {
            items.put(activity.getId(), toItem(activity, List.of()));
        }
        String weekday = date.getDayOfWeek().name().toLowerCase(Locale.ROOT);
        RecurringRoutine routine = activities.getRoutineByDay(weekday);
        if (routine != null) {
            for (Activity activity : routine.getActivities()) {
                items.put(activity.getId(), toItem(activity, activities.getRecurringDays(activity.getId())));
            }
        }
        return List.copyOf(items.values());
    }

    private EventState.Item toItem(Activity activity, List<String> days) {
        int start = activity.getFixedStartHour();
        return new EventState.Item(activity.getId(), activity.getName(), activity.getCategory(),
                activity.isFixed(), start, start + activity.getDurationHours(),
                activity.getDurationHours(), activity.getDate(), activity.getCity(), days);
    }
}
