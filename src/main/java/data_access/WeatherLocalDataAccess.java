package data_access;

import entity.City;
import entity.WeatherData;
import org.json.JSONArray;
import org.json.JSONException;
import use_case.weather.WeatherLocalDataAccessInterface;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Data Access class for weather-related data persistence.
 */
public class WeatherLocalDataAccess implements WeatherLocalDataAccessInterface {

    /**
     * Path to the .json file that the class manipulates.
     */
    private static final Path FILE_PATH = Path.of("src/main/java/data_access/data/weather.json");

    private static JSONArray loadWeatherData() throws IOException, JSONException {
        if (Files.exists(FILE_PATH) && Files.size(FILE_PATH) > 0) {
            return new JSONArray(Files.readString(FILE_PATH));
        }
        return new JSONArray();
    }

    private static void saveWeatherData(final JSONArray weatherDataJson) throws IOException {
        final int indentFactor = 4;
        Files.writeString(FILE_PATH, weatherDataJson.toString(indentFactor));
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
        if (date == null || city == null) {
            return null;
        }

        try {
            JSONArray allWeatherDataJson = loadWeatherData();
            for (int i = 0; i < allWeatherDataJson.length(); i++) {
                WeatherData weatherData = EntitiesJsonConverter.toWeatherData(allWeatherDataJson.getJSONObject(i));

                if (weatherData.getDate().equals(date) && weatherData.getCity().equals(city)) {
                    return weatherData;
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
        if (weatherData == null) {
            return;
        }

        try {
            JSONArray allWeatherDataJson = loadWeatherData();
            for (int i = 0; i < allWeatherDataJson.length(); i++) {
                WeatherData currentWeatherData = EntitiesJsonConverter.toWeatherData(
                                                 allWeatherDataJson.getJSONObject(i));

                if (currentWeatherData.getDate().equals(weatherData.getDate())
                        && currentWeatherData.getCity().equals(weatherData.getCity())) {

                    allWeatherDataJson.put(i, EntitiesJsonConverter.toJsonObject(weatherData));
                    saveWeatherData(allWeatherDataJson);
                    return;
                }
            }

            allWeatherDataJson.put(EntitiesJsonConverter.toJsonObject(weatherData));
            saveWeatherData(allWeatherDataJson);
        } catch (IOException | JSONException e) {
            System.err.println(e.getMessage());
        }
    }
}
