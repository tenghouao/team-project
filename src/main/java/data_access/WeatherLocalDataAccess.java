package data_access;

import entity.City;
import entity.WeatherData;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.weather.WeatherLocalDataAccessInterface;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class WeatherLocalDataAccess implements WeatherLocalDataAccessInterface {
    private static final Path FILE_PATH = Path.of("src/main/java/data_access/data/weather.json");

    private static JSONArray loadWeatherData() throws IOException, JSONException {
        if (Files.exists(FILE_PATH) && Files.size(FILE_PATH) > 0) {
            return new JSONArray(Files.readString(FILE_PATH));
        }
        return new JSONArray();
    }

    private static void saveWeatherData(final JSONArray weatherDataJSON) throws IOException {
        final int indentFactor = 4;
        Files.writeString(FILE_PATH, weatherDataJSON.toString(indentFactor));
    }

    private static WeatherData JSONtoWeatherData(final JSONObject weatherDataJSON) {
        return new WeatherData(weatherDataJSON.getString("date"),
                               City.fromString(weatherDataJSON.getString("city")),
                               weatherDataJSON.getDouble("temperature"),
                               weatherDataJSON.getDouble("precipitation"),
                               weatherDataJSON.getDouble("windSpeed"),
                               weatherDataJSON.getString("condition"));
    }

    /**
     * Retrieves previously cached weather data for the specified city and date.
     *
     * @param city the target City enum
     * @param date the target date in "YYYY-MM-DD" format
     * @return the cached WeatherData entity, or null if no local record exists
     */
    @Override
    public WeatherData getSavedWeather(final City city, final String date) {
        try {
            JSONArray allWeatherDataJSON = loadWeatherData();
            for (int i = 0; i < allWeatherDataJSON.length(); i++) {
                JSONObject weatherDataJSON = allWeatherDataJSON.getJSONObject(i);

                if (date.equals(weatherDataJSON.getString("date"))
                    && City.fromString(weatherDataJSON.getString("city")).equals(city)) {

                    return JSONtoWeatherData(weatherDataJSON);
                }
            }

            return null;
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    /**
     * Persists or overwrites a WeatherData record in local storage for future reuse.
     *
     * @param weatherData the WeatherData entity to save
     */
    @Override
    public void saveWeather(final WeatherData weatherData) {
        try {
            JSONObject updatedWeatherDataJSON = new JSONObject(weatherData);

            JSONArray allWeatherDataJSON = loadWeatherData();
            for (int i = 0; i < allWeatherDataJSON.length(); i++) {
                JSONObject weatherDataJSON = allWeatherDataJSON.getJSONObject(i);

                if (weatherData.getDate().equals(weatherDataJSON.getString("date"))
                    && weatherData.getCity().equals(City.fromString(weatherDataJSON.getString("city")))) {

                    allWeatherDataJSON.put(i, updatedWeatherDataJSON);
                    saveWeatherData(allWeatherDataJSON);
                    return;
                }
            }

            allWeatherDataJSON.put(updatedWeatherDataJSON);
            saveWeatherData(allWeatherDataJSON);
        } catch (IOException | JSONException e) {
        }
    }
}
