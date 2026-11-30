package data_access;

import entity.Activity;
import entity.City;
import entity.RecurringRoutine;
import use_case.activity.ActivityDataAccessInterface;
import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ActivityDataAccess implements ActivityDataAccessInterface {
    private static final Path FILE_PATH = Path.of("src/main/java/data_access/data/activities.json");

    private static JSONArray loadActivities() throws IOException, JSONException {
        if (Files.exists(FILE_PATH) && Files.size(FILE_PATH) > 0) {
            return new JSONArray(Files.readString(FILE_PATH));
        }
        return new JSONArray();
    }

    private static void saveActivities(final JSONArray activitiesJSON) throws IOException {
        final int indentFactor = 4;
        Files.writeString(FILE_PATH, activitiesJSON.toString(indentFactor));
    }

    private static Activity JSONtoActivity(final JSONObject activityJSON) {
        City city = null;
        if (activityJSON.has("city") && !activityJSON.isNull("city")) {
            city = City.fromString(activityJSON.getString("city"));
        }

        return new Activity(activityJSON.getString("id"),
                            activityJSON.getString("name"),
                            activityJSON.getString("category"),
                            activityJSON.getBoolean("fixed"),
                            activityJSON.getInt("fixedStartHour"),
                            activityJSON.getInt("durationHours"),
                            activityJSON.getString("date"),
                            city);
    }

    /**
     * Saves a new one-time activity (Use Case 1).
     *
     * @param activity the activity to save; its date must not be empty
     * @return true if the activity was saved, false if saving failed
     */
    @Override
    public boolean saveActivity(final Activity activity) {
        if (activity.getDate().isEmpty()) {
            return false;
        }

        try {
            JSONObject activityJSON = new JSONObject(activity);

            JSONArray activitiesJSON = loadActivities();
            activitiesJSON.put(activityJSON);
            saveActivities(activitiesJSON);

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
        if (!activity.getDate().isEmpty()) {
            return false;
        }

        try {
            JSONObject activityJSON = new JSONObject(activity);
            activityJSON.put("daysOfWeek", new JSONArray(daysOfWeek));

            JSONArray activitiesJSON = loadActivities();
            activitiesJSON.put(activityJSON);
            saveActivities(activitiesJSON);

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
        try {
            JSONArray activitiesJSON = loadActivities();
            for (int i = 0; i < activitiesJSON.length(); i++) {
                JSONObject activityJSON = activitiesJSON.getJSONObject(i);

                if (activity.getId().equals(activityJSON.getString("id"))) {
                    JSONObject updatedActivityJSON = new JSONObject(activity);
                    if (!daysOfWeek.isEmpty()) {
                        updatedActivityJSON.put("daysOfWeek", new JSONArray(daysOfWeek));
                    }

                    activitiesJSON.put(i, updatedActivityJSON);
                    saveActivities(activitiesJSON);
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
        try {
            JSONArray activitiesJSON = loadActivities();
            for (int i = 0; i < activitiesJSON.length(); i++) {
                JSONObject activityJSON = activitiesJSON.getJSONObject(i);

                if (activityId.equals(activityJSON.getString("id"))) {
                    activitiesJSON.remove(i);
                    saveActivities(activitiesJSON);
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
        try {
            JSONArray activitiesJSON = loadActivities();
            for (int i = 0; i < activitiesJSON.length(); i++) {
                JSONObject activityJSON = activitiesJSON.getJSONObject(i);

                if (activityId.equals(activityJSON.getString("id"))) {
                    return JSONtoActivity(activityJSON);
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
            JSONArray activitiesJSON = loadActivities();
            for (int i = 0; i < activitiesJSON.length(); i++) {
                JSONObject activityJSON = activitiesJSON.getJSONObject(i);

                if (!activityJSON.getString("date").isEmpty()) {
                    activities.add(JSONtoActivity(activityJSON));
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
        List<String> daysOfWeek = new ArrayList<>();

        try {
            JSONArray activitiesJSON = loadActivities();
            for (int i = 0; i < activitiesJSON.length(); i++) {
                JSONObject activityJSON = activitiesJSON.getJSONObject(i);

                if (activityId.equals(activityJSON.getString("id")) && activityJSON.has("daysOfWeek")) {
                    for (Object day: activityJSON.getJSONArray("daysOfWeek").toList()) {
                        daysOfWeek.add(day.toString());
                    }

                    return daysOfWeek;
                }
            }

            return daysOfWeek;
        } catch (IOException | JSONException e) {
            return daysOfWeek;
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
        List<Activity> activities = new ArrayList<>();

        try {
            JSONArray activitiesJSON = loadActivities();
            for (int i = 0; i < activitiesJSON.length(); i++) {
                JSONObject activityJSON = activitiesJSON.getJSONObject(i);

                if (activityJSON.has("daysOfWeek")) {
                    for (Object day: activityJSON.getJSONArray("daysOfWeek").toList()) {
                        if (day.toString().equals(dayOfWeek)) {
                            activities.add(JSONtoActivity(activityJSON));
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
        List<Activity> activities = new ArrayList<>();

        try {
            JSONArray activitiesJSON = loadActivities();
            for (int i = 0; i < activitiesJSON.length(); i++) {
                JSONObject activityJSON = activitiesJSON.getJSONObject(i);

                if (activityJSON.getString("date").equals(date)) {
                    activities.add(JSONtoActivity(activityJSON));
                }
            }

            return activities;
        } catch (IOException | JSONException e) {
            return activities;
        }
    }
}
