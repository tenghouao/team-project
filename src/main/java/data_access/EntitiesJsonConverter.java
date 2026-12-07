package data_access;

import entity.Activity;
import entity.City;
import entity.HourlyWeather;
import entity.WeatherData;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Convert entities to JSON and vice versa.
 */
public final class EntitiesJsonConverter {

    private EntitiesJsonConverter() {
        // This is a utility class
    }

    /**
     * Converts an Activity to a JSONObject.
     *
     * @param activity the Activity to convert
     * @return JSONObject
     */
    public static JSONObject toJsonObject(final Activity activity) {
        final JSONObject activityJson = new JSONObject();

        activityJson.put("id", activity.getId());
        activityJson.put("name", activity.getName());
        activityJson.put("category", activity.getCategory());
        activityJson.put("isFixed", activity.isFixed());
        activityJson.put("fixedStartHour", activity.getFixedStartHour());
        activityJson.put("durationHours", activity.getDurationHours());
        activityJson.put("date", activity.getDate());
        activityJson.put("city", (activity.getCity() != null) ? activity.getCity().toString() : JSONObject.NULL);

        return activityJson;
    }

    /**
     * Converts a WeatherData to a JSONObject.
     *
     * @param weatherData the WeatherData to convert
     * @return JSONObject
     */
    public static JSONObject toJsonObject(final WeatherData weatherData) {
        final JSONObject weatherDataJson = new JSONObject();

        weatherDataJson.put("date", weatherData.getDate());
        weatherDataJson.put("city", (weatherData.getCity() != null) ?
                                    weatherData.getCity().toString() : JSONObject.NULL);
        weatherDataJson.put("temperature", weatherData.getTemperature());
        weatherDataJson.put("precipitation", weatherData.getPrecipitation());
        weatherDataJson.put("windSpeed", weatherData.getWindSpeed());
        weatherDataJson.put("condition", weatherData.getCondition());

        final JSONArray hourlyForecast = new JSONArray();
        for (HourlyWeather hourlyWeather : weatherData.getHourlyForecast()) {
            hourlyForecast.put(toJsonObject(hourlyWeather));
        }
        weatherDataJson.put("hourlyForecast", hourlyForecast);

        return weatherDataJson;
    }

    /**
     * Converts a HourlyWeather to a JSONObject.
     *
     * @param hourlyWeather the HourlyWeather to convert
     * @return JSONObject
     */
    public static JSONObject toJsonObject(final HourlyWeather hourlyWeather) {
        final JSONObject hourlyWeatherJson = new JSONObject();

        hourlyWeatherJson.put("hour", hourlyWeather.getHour());
        hourlyWeatherJson.put("temperature", hourlyWeather.getTemperature());
        hourlyWeatherJson.put("precipitationProbability", hourlyWeather.getPrecipitationProbability());
        hourlyWeatherJson.put("condition", hourlyWeather.getCondition());

        return hourlyWeatherJson;
    }


    /**
     * Converts a JSONObject to an Activity.
     *
     * @param activityJson the JSONObject to convert
     * @return Activity
     */
    public static Activity toActivity(final JSONObject activityJson) {
        return new Activity(
                activityJson.getString("id"),
                activityJson.getString("name"),
                activityJson.getString("category"),
                activityJson.getBoolean("isFixed"),
                activityJson.getInt("fixedStartHour"),
                activityJson.getInt("durationHours"),
                activityJson.getString("date"),
                (!activityJson.isNull("city")) ? City.fromString(activityJson.getString("city")) : null);
    }

    /**
     * Converts a JSONObject to a WeatherData.
     *
     * @param weatherDataJson the JSONObject to convert
     * @return WeatherData
     */
    public static WeatherData toWeatherData(final JSONObject weatherDataJson) {
        final List<HourlyWeather> hourlyForecast = new ArrayList<>();
        final JSONArray hourlyForecastJson = weatherDataJson.getJSONArray("hourlyForecast");
        for (int i = 0; i < hourlyForecastJson.length(); i++) {
            hourlyForecast.add(toHourlyWeather(hourlyForecastJson.getJSONObject(i)));
        }

        return new WeatherData(
                weatherDataJson.getString("date"),
                (!weatherDataJson.isNull("city")) ? City.fromString(weatherDataJson.getString("city")) : null,
                weatherDataJson.getDouble("temperature"),
                weatherDataJson.getDouble("precipitation"),
                weatherDataJson.getDouble("windSpeed"),
                weatherDataJson.getString("condition"),
                hourlyForecast);
    }

    /**
     * Converts a JSONObject to a HourlyWeather.
     *
     * @param hourlyWeatherJson the JSONObject to convert
     * @return HourlyWeather
     */
    public static HourlyWeather toHourlyWeather(final JSONObject hourlyWeatherJson) {
        return new HourlyWeather(
                hourlyWeatherJson.getInt("hour"),
                hourlyWeatherJson.getDouble("temperature"),
                hourlyWeatherJson.getInt("precipitationProbability"),
                hourlyWeatherJson.getString("condition"));
    }
}
