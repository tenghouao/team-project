package app.demo;

import entity.Activity;
import entity.RecurringRoutine;
import use_case.activity.ActivityDataAccessInterface;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Temporary in-memory UC5 substitute. Data is discarded on exit. */
public final class DemoActivityStore implements ActivityDataAccessInterface {
    private final Map<String, Activity> activities = new LinkedHashMap<>();
    private final Map<String, List<String>> recurringDays = new LinkedHashMap<>();

    @Override
    public boolean saveActivity(Activity activity) {
        return saveRecurringActivity(activity, List.of());
    }

    @Override
    public boolean saveRecurringActivity(Activity activity, List<String> days) {
        if (activities.putIfAbsent(activity.getId(), activity) != null) {
            return false;
        }
        recurringDays.put(activity.getId(), List.copyOf(days));
        return true;
    }

    @Override
    public boolean updateActivity(Activity activity, List<String> days) {
        if (activities.replace(activity.getId(), activity) == null) {
            return false;
        }
        recurringDays.put(activity.getId(), List.copyOf(days));
        return true;
    }

    @Override
    public boolean deleteActivityById(String id) {
        recurringDays.remove(id);
        return activities.remove(id) != null;
    }

    @Override
    public Activity getActivityById(String id) {
        return activities.get(id);
    }

    @Override
    public List<Activity> getAllOneTimeActivities() {
        return activities.values().stream()
                .filter(activity -> getRecurringDays(activity.getId()).isEmpty())
                .collect(Collectors.toList());
    }

    @Override
    public List<String> getRecurringDays(String id) {
        return recurringDays.getOrDefault(id, List.of());
    }

    @Override
    public RecurringRoutine getRoutineByDay(String day) {
        List<Activity> daily = activities.values().stream()
                .filter(activity -> getRecurringDays(activity.getId()).contains(day))
                .collect(Collectors.toList());
        return new RecurringRoutine(day, daily);
    }

    @Override
    public List<Activity> getEventsByDate(String date) {
        return getAllOneTimeActivities().stream()
                .filter(activity -> date.equals(activity.getDate()))
                .collect(Collectors.toList());
    }
}
