package data_access;

import entity.City;
import entity.WeatherData;
import org.json.JSONArray;
import org.json.JSONException;
import use_case.weather.WeatherLocalDataAccessInterface;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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

    private static void saveWeatherData(final JSONArray weatherDataJSON) throws IOException {
        final int indentFactor = 4;
        Files.writeString(FILE_PATH, weatherDataJSON.toString(indentFactor));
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
            JSONArray allWeatherDataJSON = loadWeatherData();
            for (int i = 0; i < allWeatherDataJSON.length(); i++) {
                WeatherData weatherData = EntitiesJSONConverter.toWeatherData(allWeatherDataJSON.getJSONObject(i));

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
            JSONArray allWeatherDataJSON = loadWeatherData();
            for (int i = 0; i < allWeatherDataJSON.length(); i++) {
                WeatherData currentWeatherData = EntitiesJSONConverter.toWeatherData(allWeatherDataJSON.getJSONObject(i));

                if (currentWeatherData.getDate().equals(weatherData.getDate())
                    && currentWeatherData.getCity().equals(weatherData.getCity())) {

                    allWeatherDataJSON.put(i, EntitiesJSONConverter.toJSONObject(weatherData));
                    saveWeatherData(allWeatherDataJSON);
                    return;
                }
            }

            allWeatherDataJSON.put(EntitiesJSONConverter.toJSONObject(weatherData));
            saveWeatherData(allWeatherDataJSON);
        } catch (IOException | JSONException e) {
        }
    }
}
