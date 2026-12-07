package data_access;

import entity.Activity;
import entity.RecurringRoutine;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.activity.ActivityDataAccessInterface;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access class for activities-related data persistence.
 */
public class ActivityDataAccess implements ActivityDataAccessInterface {

    /**
     * Path to the .json file that the class manipulates.
     */
    private static final Path FILE_PATH = Path.of("src/main/java/data_access/data/activities.json");

    private static JSONArray loadActivities() throws IOException, JSONException {
        if (Files.exists(FILE_PATH) && Files.size(FILE_PATH) > 0) {
            return new JSONArray(Files.readString(FILE_PATH));
        }
        return new JSONArray();
    }

    private static void saveActivities(final JSONArray activitiesJson) throws IOException {
        final int indentFactor = 4;
        Files.writeString(FILE_PATH, activitiesJson.toString(indentFactor));
    }


    /**
     * Saves a new one-time activity (Use Case 1).
     *
     * @param activity the activity to save; its date must not be empty
     * @return true if the activity was saved, false if saving failed
     */
    @Override
    public boolean saveActivity(final Activity activity) {
        if (activity == null) {
            return false;
        }
        if (activity.getDate().isEmpty()) {
            return false;
        }

        try {
            JSONObject activityJson = EntitiesJsonConverter.toJsonObject(activity);

            JSONArray activitiesJson = loadActivities();
            activitiesJson.put(activityJson);
            saveActivities(activitiesJson);

            return true;
        } catch (IOException | JSONException e) {
            return false;
        }
    }

    /**
     * Saves a new recurring activity on each of the given days of the week (Use Case 4).
     * The same Activity (same ID) is added to the routine of every listed day.
     *
     * @param activity   the activity to save; its date should be ""
     * @param daysOfWeek lowercase day names, e.g. ["monday", "wednesday"]
     * @return true if the activity was saved, false if saving failed
     */
    @Override
    public boolean saveRecurringActivity(final Activity activity, final List<String> daysOfWeek) {
        if (activity == null || daysOfWeek == null) {
            return false;
        }
        if (!activity.getDate().isEmpty()) {
            return false;
        }

        try {
            JSONObject activityJson = EntitiesJsonConverter.toJsonObject(activity);
            activityJson.put("daysOfWeek", new JSONArray(daysOfWeek));

            JSONArray activitiesJson = loadActivities();
            activitiesJson.put(activityJson);
            saveActivities(activitiesJson);

            return true;
        } catch (IOException | JSONException e) {
            return false;
        }
    }

    /**
     * Replaces the stored activity that has the same ID as the given activity (Use Case 2).
     * For a recurring activity, every occurrence is replaced and the activity is
     * moved to exactly the given days of the week.
     *
     * @param activity   the updated activity; its ID must match an existing activity
     * @param daysOfWeek the days a recurring activity repeats on, or an empty list
     *                   for a one-time activity
     * @return true if the activity was updated, false if updating failed
     */
    @Override
    public boolean updateActivity(final Activity activity, final List<String> daysOfWeek) {
        if (activity == null || daysOfWeek == null) {
            return false;
        }

        try {
            JSONObject targetActivityJson = EntitiesJsonConverter.toJsonObject(activity);

            JSONArray activitiesJson = loadActivities();
            for (int i = 0; i < activitiesJson.length(); i++) {
                JSONObject activityJson = activitiesJson.getJSONObject(i);

                if (activityJson.getString("id").equals(targetActivityJson.getString("id"))) {
                    if (!daysOfWeek.isEmpty()) {
                        targetActivityJson.put("daysOfWeek", new JSONArray(daysOfWeek));
                    }

                    activitiesJson.put(i, targetActivityJson);
                    saveActivities(activitiesJson);
                    return true;
                }
            }

            return false;
        } catch (IOException | JSONException e) {
            return false;
        }
    }

    /**
     * Deletes the activity with the given ID, including every occurrence
     * of a recurring activity (Use Case 3).
     *
     * @param activityId the ID of the activity to delete
     * @return true if the activity was deleted, false if deleting failed
     */
    @Override
    public boolean deleteActivityById(final String activityId) {
        if (activityId == null) {
            return false;
        }

        try {
            JSONArray activitiesJson = loadActivities();
            for (int i = 0; i < activitiesJson.length(); i++) {
                JSONObject activityJson = activitiesJson.getJSONObject(i);

                if (EntitiesJsonConverter.toActivity(activityJson).getId().equals(activityId)) {
                    activitiesJson.remove(i);
                    saveActivities(activitiesJson);
                    return true;
                }
            }

            return false;
        } catch (IOException | JSONException e) {
            return false;
        }
    }

    /**
     * Returns the activity with the given ID.
     *
     * @param activityId the ID of the activity
     * @return the Activity, or null if no activity has this ID
     */
    @Override
    public Activity getActivityById(final String activityId) {
        if (activityId == null) {
            return null;
        }

        try {
            JSONArray activitiesJson = loadActivities();
            for (int i = 0; i < activitiesJson.length(); i++) {
                Activity activity = EntitiesJsonConverter.toActivity(activitiesJson.getJSONObject(i));

                if (activity.getId().equals(activityId)) {
                    return activity;
                }
            }

            return null;
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    /**
     * Returns every one-time activity (every activity whose date is not empty).
     * Used to find one-time events that fall on the weekdays of a recurring activity.
     *
     * @return all one-time activities, or an empty list if there are none
     */
    @Override
    public List<Activity> getAllOneTimeActivities() {
        List<Activity> activities = new ArrayList<>();

        try {
            JSONArray activitiesJson = loadActivities();
            for (int i = 0; i < activitiesJson.length(); i++) {
                Activity activity = EntitiesJsonConverter.toActivity(activitiesJson.getJSONObject(i));

                if (!activity.getDate().isEmpty()) {
                    activities.add(activity);
                }
            }

            return activities;
        } catch (IOException | JSONException e) {
            return activities;
        }
    }

    /**
     * Returns the days of the week a recurring activity repeats on.
     *
     * @param activityId the ID of the activity
     * @return lowercase day names, or an empty list if the activity is one-time or not found
     */
    @Override
    public List<String> getRecurringDays(final String activityId) {
        if (activityId == null) {
            return new ArrayList<>();
        }

        try {
            JSONArray activitiesJson = loadActivities();
            for (int i = 0; i < activitiesJson.length(); i++) {
                JSONObject activityJson = activitiesJson.getJSONObject(i);

                if (EntitiesJsonConverter.toActivity(activityJson).getId().equals(activityId)
                        && activityJson.has("daysOfWeek")) {
                    List<String> daysOfWeek = new ArrayList<>();
                    for (Object day : activityJson.getJSONArray("daysOfWeek").toList()) {
                        daysOfWeek.add(day.toString());
                    }

                    return daysOfWeek;
                }
            }

            return new ArrayList<>();
        } catch (IOException | JSONException e) {
            return new ArrayList<>();
        }
    }

    /**
     * Retrieves the saved weekly recurring routine for a given day of the week.
     *
     * @param dayOfWeek the lowercase day name (e.g., "monday", "thursday")
     * @return the RecurringRoutine for that day, or null if none exists
     */
    @Override
    public RecurringRoutine getRoutineByDay(final String dayOfWeek) {
        if (dayOfWeek == null) {
            return null;
        }

        List<Activity> activities = new ArrayList<>();

        try {
            JSONArray activitiesJson = loadActivities();
            for (int i = 0; i < activitiesJson.length(); i++) {
                JSONObject activityJson = activitiesJson.getJSONObject(i);

                if (activityJson.has("daysOfWeek")) {
                    for (Object day : activityJson.getJSONArray("daysOfWeek").toList()) {
                        if (day.toString().equals(dayOfWeek)) {
                            activities.add(EntitiesJsonConverter.toActivity(activityJson));
                        }
                    }
                }
            }

            if (activities.isEmpty()) {
                return null;
            }

            return new RecurringRoutine(dayOfWeek, activities);
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    /**
     * Retrieves all saved one-time events scheduled for a specific calendar date.
     *
     * @param date the target date in "YYYY-MM-DD" format
     * @return a list of one-time Activity entities for that date, or an empty list if none
     */
    @Override
    public List<Activity> getEventsByDate(final String date) {
        if (date == null) {
            return new ArrayList<>();
        }

        List<Activity> activities = new ArrayList<>();

        try {
            JSONArray activitiesJson = loadActivities();
            for (int i = 0; i < activitiesJson.length(); i++) {
                Activity activity = EntitiesJsonConverter.toActivity(activitiesJson.getJSONObject(i));

                if (activity.getDate().equals(date)) {
                    activities.add(activity);
                }
            }

            return activities;
        } catch (IOException | JSONException e) {
            return activities;
        }
    }
}
