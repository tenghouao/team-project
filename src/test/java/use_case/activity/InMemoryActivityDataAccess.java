package use_case.activity;

import entity.Activity;
import entity.RecurringRoutine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory ActivityDataAccessInterface shared by the activity use case tests (UC1-4).
 * Stores activities in maps instead of a file, and can be told to fail every write
 * to test the "system cannot record the event" extensions.
 */
public class InMemoryActivityDataAccess implements ActivityDataAccessInterface {

    private final Map<String, Activity> activities = new LinkedHashMap<>();
    private final Map<String, List<String>> recurringDays = new HashMap<>();
    private boolean failWrites;

    /**
     * Makes every save, update, and delete return false from now on.
     */
    public void failAllWrites() {
        this.failWrites = true;
    }

    /**
     * Adds a one-time activity directly, as test setup.
     *
     * @param activity the activity; its date should not be empty
     */
    public void addOneTime(Activity activity) {
        activities.put(activity.getId(), activity);
    }

    /**
     * Adds a recurring activity directly, as test setup.
     *
     * @param activity   the activity; its date should be ""
     * @param daysOfWeek lowercase day names
     */
    public void addRecurring(Activity activity, List<String> daysOfWeek) {
        activities.put(activity.getId(), activity);
        recurringDays.put(activity.getId(), new ArrayList<>(daysOfWeek));
    }

    /**
     * Returns the number of stored activities.
     *
     * @return the number of activities
     */
    public int size() {
        return activities.size();
    }

    @Override
    public RecurringRoutine getRoutineByDay(String dayOfWeek) {
        List<Activity> routine = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : recurringDays.entrySet()) {
            if (entry.getValue().contains(dayOfWeek)) {
                routine.add(activities.get(entry.getKey()));
            }
        }
        return new RecurringRoutine(dayOfWeek, routine);
    }

    @Override
    public List<Activity> getEventsByDate(String date) {
        List<Activity> events = new ArrayList<>();
        for (Activity activity : activities.values()) {
            if (activity.getDate().equals(date)) {
                events.add(activity);
            }
        }
        return events;
    }

    @Override
    public boolean saveActivity(Activity activity) {
        if (failWrites) {
            return false;
        }
        activities.put(activity.getId(), activity);
        return true;
    }

    @Override
    public boolean saveRecurringActivity(Activity activity, List<String> daysOfWeek) {
        if (failWrites) {
            return false;
        }
        addRecurring(activity, daysOfWeek);
        return true;
    }

    @Override
    public boolean updateActivity(Activity activity, List<String> daysOfWeek) {
        if (failWrites || !activities.containsKey(activity.getId())) {
            return false;
        }
        activities.put(activity.getId(), activity);
        if (daysOfWeek.isEmpty()) {
            recurringDays.remove(activity.getId());
        } else {
            recurringDays.put(activity.getId(), new ArrayList<>(daysOfWeek));
        }
        return true;
    }

    @Override
    public boolean deleteActivityById(String activityId) {
        if (failWrites) {
            return false;
        }
        recurringDays.remove(activityId);
        return activities.remove(activityId) != null;
    }

    @Override
    public Activity getActivityById(String activityId) {
        return activities.get(activityId);
    }

    @Override
    public List<Activity> getAllOneTimeActivities() {
        List<Activity> oneTime = new ArrayList<>();
        for (Activity activity : activities.values()) {
            if (!activity.getDate().isEmpty()) {
                oneTime.add(activity);
            }
        }
        return oneTime;
    }

    @Override
    public List<String> getRecurringDays(String activityId) {
        List<String> days = recurringDays.get(activityId);
        if (days == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(days);
    }
}
