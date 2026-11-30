package data_access;

import entity.City;
import entity.HourlyWeather;
import entity.WeatherData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Unit tests for OpenMeteoWeatherDao JSON parsing and HourlyWeather entity behavior.
 */
public class OpenMeteoWeatherDaoTest {

    private final OpenMeteoWeatherDao weatherDao = new OpenMeteoWeatherDao();

    /**
     * Verifies both daily summary metrics and hourly entries are parsed accurately without
     * cross-talk between the hourly and daily weather_code arrays.
     */
    @Test
    public void testParseWeatherResponseExtractsDailyAndHourlyData() {
        String sampleJson = "{"
                + "\"hourly_units\":{\"temperature_2m\":\"C\",\"weather_code\":\"wmo\"},"
                + "\"hourly\":{"
                + "\"temperature_2m\":[2.5, 4.0, 6.5],"
                + "\"precipitation_probability\":[10, null, 85],"
                + "\"weather_code\":[0, 3, 61]"
                + "},"
                + "\"daily\":{"
                + "\"temperature_2m_max\":[7.5],"
                + "\"precipitation_sum\":[8.7],"
                + "\"wind_speed_10m_max\":[27.5],"
                + "\"weather_code\":[73]"
                + "}"
                + "}";

        WeatherData result = weatherDao.parseWeatherResponse(
                sampleJson, City.TORONTO, "2026-12-01");

        Assertions.assertNotNull(result);
        Assertions.assertEquals("2026-12-01", result.getDate());
        Assertions.assertEquals(City.TORONTO, result.getCity());
        Assertions.assertEquals(7.5, result.getTemperature());
        Assertions.assertEquals(8.7, result.getPrecipitation());
        Assertions.assertEquals(27.5, result.getWindSpeed());
        Assertions.assertEquals("Snow", result.getCondition());

        List<HourlyWeather> hourly = result.getHourlyForecast();
        Assertions.assertEquals(3, hourly.size());

        Assertions.assertEquals(0, hourly.get(0).getHour());
        Assertions.assertEquals("00:00", hourly.get(0).getFormattedHour());
        Assertions.assertEquals(2.5, hourly.get(0).getTemperature());
        Assertions.assertEquals(10, hourly.get(0).getPrecipitationProbability());
        Assertions.assertEquals("Clear sky", hourly.get(0).getCondition());

        Assertions.assertEquals(1, hourly.get(1).getHour());
        Assertions.assertEquals(0, hourly.get(1).getPrecipitationProbability());
        Assertions.assertEquals("Partly cloudy", hourly.get(1).getCondition());

        Assertions.assertEquals(2, hourly.get(2).getHour());
        Assertions.assertEquals(85, hourly.get(2).getPrecipitationProbability());
        Assertions.assertEquals("Rain", hourly.get(2).getCondition());
    }

    /**
     * Verifies missing hourly section still succeeds with daily summary and an empty hourly list.
     */
    @Test
    public void testParseWeatherResponseWithoutHourlyReturnsEmptyHourlyList() {
        String dailyOnlyJson = "{"
                + "\"daily\":{"
                + "\"temperature_2m_max\":[18.0],"
                + "\"precipitation_sum\":[0.0],"
                + "\"wind_speed_10m_max\":[10.0],"
                + "\"weather_code\":[0]"
                + "}"
                + "}";

        WeatherData result = weatherDao.parseWeatherResponse(
                dailyOnlyJson, City.MONTREAL, "2026-12-01");

        Assertions.assertNotNull(result);
        Assertions.assertEquals("Clear sky", result.getCondition());
        Assertions.assertTrue(result.getHourlyForecast().isEmpty());
    }

    /**
     * Verifies null or malformed responses without a daily section safely return null.
     */
    @Test
    public void testParseInvalidJsonReturnsNull() {
        Assertions.assertNull(weatherDao.parseWeatherResponse(null, City.TORONTO, "2026-12-01"));
        Assertions.assertNull(weatherDao.parseWeatherResponse("{}", City.TORONTO, "2026-12-01"));
    }

    /**
     * Verifies HourlyWeather clamps precipitation probability to 0-100 and guards null condition.
     */
    @Test
    public void testHourlyWeatherSanitizesProbabilityAndNullCondition() {
        HourlyWeather clampedHigh = new HourlyWeather(9, 14.0, 120, null);
        HourlyWeather clampedLow = new HourlyWeather(15, 11.0, -5, "  Rain  ");

        Assertions.assertEquals("09:00", clampedHigh.getFormattedHour());
        Assertions.assertEquals(100, clampedHigh.getPrecipitationProbability());
        Assertions.assertEquals("Unknown", clampedHigh.getCondition());

        Assertions.assertEquals("15:00", clampedLow.getFormattedHour());
        Assertions.assertEquals(0, clampedLow.getPrecipitationProbability());
        Assertions.assertEquals("Rain", clampedLow.getCondition());
    }
}