package app.demo;

import entity.City;
import entity.WeatherData;
import use_case.weather.WeatherApiDataAccessInterface;
import use_case.weather.WeatherLocalDataAccessInterface;

import java.util.HashMap;
import java.util.Map;

/** Temporary UC7 cache and explicitly synthetic UC6 fixtures. */
public final class DemoWeatherStore implements WeatherApiDataAccessInterface, WeatherLocalDataAccessInterface {
    private final Map<String, WeatherData> cache = new HashMap<>();

    @Override
    public WeatherData fetchWeatherFromApi(City city, String date) {
        return new WeatherData(date, city, 19, 0, 12, "Clear sky");
    }

    @Override
    public WeatherData getSavedWeather(City city, String date) {
        return cache.get(city.name() + date);
    }

    @Override
    public void saveWeather(WeatherData data) {
        cache.put(data.getCity().name() + data.getDate(), data);
    }

    /** Returns the synthetic temperature for the hourly preview card. */
    public static int sampleTemperature(int hour) {
        return hour < 8 ? 12 : hour < 17 ? 19 : 15;
    }
}
