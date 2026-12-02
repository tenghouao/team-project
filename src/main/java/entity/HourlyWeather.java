package entity;

/**
 * Core entity representing a single hour's weather forecast snapshot for UI display.
 */
public class HourlyWeather {

    private static final int MIN_PROBABILITY = 0;
    private static final int MAX_PROBABILITY = 100;

    private final int hour;
    private final double temperature;
    private final int precipitationProbability;
    private final String condition;

    /**
     * Constructs an HourlyWeather snapshot for a specific hour of the day.
     *
     * @param hour                     the hour of the day (0-23)
     * @param temperature              the forecast temperature in degrees Celsius
     * @param precipitationProbability the chance of precipitation as a percentage (0-100)
     * @param condition                a short text description of the weather condition
     */
    public HourlyWeather(int hour, double temperature,
                         int precipitationProbability, String condition) {
        this.hour = hour;
        this.temperature = temperature;
        this.precipitationProbability = Math.max(
                MIN_PROBABILITY, Math.min(MAX_PROBABILITY, precipitationProbability));
        if (condition != null && !condition.trim().isEmpty()) {
            this.condition = condition.trim();
        } else {
            this.condition = "Unknown";
        }
    }

    /**
     * Returns the hour of the day for this forecast entry.
     *
     * @return the hour in 24-hour format (0-23)
     */
    public int getHour() {
        return hour;
    }

    /**
     * Returns the hour formatted as "HH:00" for convenient UI display.
     *
     * @return the formatted hour string (e.g., "07:00", "14:00")
     */
    public String getFormattedHour() {
        return String.format("%02d:00", hour);
    }

    /**
     * Returns the forecast temperature for this hour.
     *
     * @return the temperature in degrees Celsius
     */
    public double getTemperature() {
        return temperature;
    }

    /**
     * Returns the probability of precipitation for this hour.
     *
     * @return the precipitation probability percentage (0-100)
     */
    public int getPrecipitationProbability() {
        return precipitationProbability;
    }

    /**
     * Returns the human-readable weather condition text for icon mapping and display.
     *
     * @return the weather condition description (never null)
     */
    public String getCondition() {
        return condition;
    }
}