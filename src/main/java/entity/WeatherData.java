package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Core entity storing daily weather forecast metrics and optional hourly snapshots
 * for a specific City and date.
 */
public class WeatherData {

    private final String date;
    private final City city;
    private final double temperature;
    private final double precipitation;
    private final double windSpeed;
    private final String condition;
    private final List<HourlyWeather> hourlyForecast;

    /**
     * Constructs a WeatherData entity with daily summary metrics and an empty hourly list.
     *
     * @param date          the forecast date in "YYYY-MM-DD" format
     * @param city          the City enum for this weather record
     * @param temperature   the daily maximum temperature in degrees Celsius
     * @param precipitation the daily total precipitation in millimeters
     * @param windSpeed     the daily maximum wind speed in km/h
     * @param condition     a short text description of the weather condition
     */
    public WeatherData(String date, City city, double temperature,
                       double precipitation, double windSpeed, String condition) {
        this(date, city, temperature, precipitation, windSpeed, condition, Collections.emptyList());
    }

    /**
     * Constructs a WeatherData entity with both daily summary metrics and hourly forecasts.
     *
     * @param date           the forecast date in "YYYY-MM-DD" format
     * @param city           the City enum for this weather record
     * @param temperature    the daily maximum temperature in degrees Celsius
     * @param precipitation  the daily total precipitation in millimeters
     * @param windSpeed      the daily maximum wind speed in km/h
     * @param condition      a short text description of the weather condition
     * @param hourlyForecast the list of hourly weather snapshots (empty list if null)
     */
    public WeatherData(String date, City city, double temperature,
                       double precipitation, double windSpeed, String condition,
                       List<HourlyWeather> hourlyForecast) {
        if (date != null) {
            this.date = date.trim();
        } else {
            this.date = "";
        }
        this.city = city;
        this.temperature = temperature;
        this.precipitation = precipitation;
        this.windSpeed = windSpeed;
        if (condition != null) {
            this.condition = condition;
        } else {
            this.condition = "Unknown";
        }
        if (hourlyForecast != null) {
            this.hourlyForecast = new ArrayList<>(hourlyForecast);
        } else {
            this.hourlyForecast = new ArrayList<>();
        }
    }

    /**
     * Returns the date of this weather forecast.
     *
     * @return the date string in "YYYY-MM-DD" format
     */
    public String getDate() {
        return date;
    }

    /**
     * Returns the City for this weather forecast.
     *
     * @return the City enum constant
     */
    public City getCity() {
        return city;
    }

    /**
     * Returns the daily maximum temperature.
     *
     * @return the temperature in degrees Celsius
     */
    public double getTemperature() {
        return temperature;
    }

    /**
     * Returns the daily total precipitation.
     *
     * @return the precipitation in millimeters
     */
    public double getPrecipitation() {
        return precipitation;
    }

    /**
     * Returns the daily maximum wind speed.
     *
     * @return the wind speed in km/h
     */
    public double getWindSpeed() {
        return windSpeed;
    }

    /**
     * Returns the human-readable daily weather condition summary.
     *
     * @return the weather condition description
     */
    public String getCondition() {
        return condition;
    }

    /**
     * Returns a defensive copy of the hourly weather forecast list for this date.
     *
     * @return a list of HourlyWeather snapshots (never null; may be empty if unavailable)
     */
    public List<HourlyWeather> getHourlyForecast() {
        return new ArrayList<>(hourlyForecast);
    }
}