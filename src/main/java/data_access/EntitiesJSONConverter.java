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
public final class EntitiesJSONConverter {

    private EntitiesJSONConverter() {
        // This is a utility class
    }

    /**
     *
     * @param activity the Activity to convert
     * @return JSONObject
     */
    public static JSONObject toJSONObject(final Activity activity) {
        final JSONObject activityJSON = new JSONObject();

        activityJSON.put("id", activity.getId());
        activityJSON.put("name", activity.getName());
        activityJSON.put("category", activity.getCategory());
        activityJSON.put("isFixed", activity.isFixed());
        activityJSON.put("fixedStartHour", activity.getFixedStartHour());
        activityJSON.put("durationHours", activity.getDurationHours());
        activityJSON.put("date", activity.getDate());
        activityJSON.put("city", (activity.getCity() != null) ? activity.getCity().toString() : JSONObject.NULL);

        return activityJSON;
    }

    /**
     *
     * @param weatherData the WeatherData to convert
     * @return JSONObject
     */
    public static JSONObject toJSONObject(final WeatherData weatherData) {
        final JSONObject weatherDataJSON = new JSONObject();

        weatherDataJSON.put("date", weatherData.getDate());
        weatherDataJSON.put("city", (weatherData.getCity() != null) ? weatherData.getCity().toString() : JSONObject.NULL);
        weatherDataJSON.put("temperature", weatherData.getTemperature());
        weatherDataJSON.put("precipitation", weatherData.getPrecipitation());
        weatherDataJSON.put("windSpeed", weatherData.getWindSpeed());
        weatherDataJSON.put("condition", weatherData.getCondition());

        final JSONArray hourlyForecast = new JSONArray();
        for (HourlyWeather hourlyWeather: weatherData.getHourlyForecast()) {
            hourlyForecast.put(toJSONObject(hourlyWeather));
        }
        weatherDataJSON.put("hourlyForecast", hourlyForecast);

        return weatherDataJSON;
    }

    /**
     *
     * @param hourlyWeather the HourlyWeather to convert
     * @return JSONObject
     */
    public static JSONObject toJSONObject(final HourlyWeather hourlyWeather) {
        final JSONObject hourlyWeatherJSON = new JSONObject();

        hourlyWeatherJSON.put("hour", hourlyWeather.getHour());
        hourlyWeatherJSON.put("temperature", hourlyWeather.getTemperature());
        hourlyWeatherJSON.put("precipitationProbability", hourlyWeather.getPrecipitationProbability());
        hourlyWeatherJSON.put("condition", hourlyWeather.getCondition());

        return hourlyWeatherJSON;
    }


    /**
     *
     * @param activityJSON the JSONObject to convert
     * @return Activity
     */
    public static Activity toActivity(final JSONObject activityJSON) {
        return new Activity(
                activityJSON.getString("id"),
                activityJSON.getString("name"),
                activityJSON.getString("category"),
                activityJSON.getBoolean("isFixed"),
                activityJSON.getInt("fixedStartHour"),
                activityJSON.getInt("durationHours"),
                activityJSON.getString("date"),
                (!activityJSON.isNull("city")) ? City.fromString(activityJSON.getString("city")) : null);
    }

    /**
     *
     * @param weatherDataJSON the JSONObject to convert
     * @return WeatherData
     */
    public static WeatherData toWeatherData(final JSONObject weatherDataJSON) {
        final List<HourlyWeather> hourlyForecast = new ArrayList<>();
        final JSONArray hourlyForecastJSON = weatherDataJSON.getJSONArray("hourlyForecast");
        for (int i = 0; i < hourlyForecastJSON.length(); i++) {
            hourlyForecast.add(toHourlyWeather(hourlyForecastJSON.getJSONObject(i)));
        }

        return new WeatherData(
                weatherDataJSON.getString("date"),
                (!weatherDataJSON.isNull("city")) ? City.fromString(weatherDataJSON.getString("city")) : null,
                weatherDataJSON.getDouble("temperature"),
                weatherDataJSON.getDouble("precipitation"),
                weatherDataJSON.getDouble("windSpeed"),
                weatherDataJSON.getString("condition"),
                hourlyForecast);
    }

    /**
     *
     * @param hourlyWeatherJSON the JSONObject to convert
     * @return HourlyWeather
     */
    public static HourlyWeather toHourlyWeather(final JSONObject hourlyWeatherJSON) {
        return new HourlyWeather(
                hourlyWeatherJSON.getInt("hour"),
                hourlyWeatherJSON.getDouble("temperature"),
                hourlyWeatherJSON.getInt("precipitationProbability"),
                hourlyWeatherJSON.getString("condition"));
    }
}
