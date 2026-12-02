package data_access;

import entity.City;
import entity.HourlyWeather;
import entity.WeatherData;
import use_case.weather.WeatherApiDataAccessInterface;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data Access Object that fetches real daily and hourly weather forecasts from Open-Meteo
 * using coordinates stored in the City enum and standard Java networking classes.
 */
public class OpenMeteoWeatherDao implements WeatherApiDataAccessInterface {

    private static final int TIMEOUT_MS = 5000;
    private static final int HTTP_OK = 200;
    private static final int HOURS_IN_DAY = 24;

    /**
     * Constructs an OpenMeteoWeatherDao instance.
     */
    public OpenMeteoWeatherDao() {
    }

    /**
     * Fetches daily summary and hourly weather forecast metrics from Open-Meteo
     * for the specified City and date.
     *
     * @param city the target City enum providing latitude and longitude
     * @param date the target date in "YYYY-MM-DD" format
     * @return a populated WeatherData entity, or null if the request fails or data is invalid
     */
    @Override
    public WeatherData fetchWeatherFromApi(City city, String date) {
        if (city == null || date == null || date.trim().isEmpty()) {
            return null;
        }

        String cleanDate = date.trim();
        try {
            String weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude="
                    + city.getLatitude()
                    + "&longitude=" + city.getLongitude()
                    + "&daily=temperature_2m_max,precipitation_sum,wind_speed_10m_max,weather_code"
                    + "&hourly=temperature_2m,precipitation_probability,weather_code"
                    + "&timezone=auto&start_date=" + cleanDate
                    + "&end_date=" + cleanDate;

            String weatherResponse = sendGetRequest(weatherUrl);
            return parseWeatherResponse(weatherResponse, city, cleanDate);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Parses a raw Open-Meteo JSON response into a WeatherData entity with hourly entries.
     * Package-private to allow deterministic offline unit testing.
     *
     * @param weatherResponse the raw JSON string returned by Open-Meteo
     * @param city            the target City enum
     * @param cleanDate       the trimmed date string in "YYYY-MM-DD" format
     * @return a populated WeatherData entity, or null if the daily section is missing
     */
    WeatherData parseWeatherResponse(String weatherResponse, City city, String cleanDate) {
        if (weatherResponse == null || !weatherResponse.contains("\"daily\":")) {
            return null;
        }

        String dailySection = extractObjectSection(weatherResponse, "\"daily\":");
        if (dailySection.isEmpty()) {
            return null;
        }

        double temperature = extractNumber(dailySection, "\"temperature_2m_max\":[");
        double precipitation = extractNumber(dailySection, "\"precipitation_sum\":[");
        double windSpeed = extractNumber(dailySection, "\"wind_speed_10m_max\":[");
        int weatherCode = (int) Math.round(extractNumber(dailySection, "\"weather_code\":["));
        String condition = translateWeatherCode(weatherCode);

        List<HourlyWeather> hourlyForecast = parseHourlyForecast(weatherResponse);

        return new WeatherData(
                cleanDate, city, temperature, precipitation, windSpeed, condition, hourlyForecast);
    }

    private List<HourlyWeather> parseHourlyForecast(String weatherResponse) {
        String hourlySection = extractObjectSection(weatherResponse, "\"hourly\":");
        if (hourlySection.isEmpty()) {
            return Collections.emptyList();
        }

        List<Double> temperatures = extractDoubleArray(hourlySection, "\"temperature_2m\":[");
        List<Double> precipProbs = extractDoubleArray(
                hourlySection, "\"precipitation_probability\":[");
        List<Double> weatherCodes = extractDoubleArray(hourlySection, "\"weather_code\":[");

        int count = Math.min(HOURS_IN_DAY, temperatures.size());
        List<HourlyWeather> hourlyList = new ArrayList<>(count);
        for (int hour = 0; hour < count; hour++) {
            double hourlyTemp = temperatures.get(hour);
            int precipProb = 0;
            if (hour < precipProbs.size()) {
                precipProb = (int) Math.round(precipProbs.get(hour));
            }
            int code = 0;
            if (hour < weatherCodes.size()) {
                code = (int) Math.round(weatherCodes.get(hour));
            }
            hourlyList.add(new HourlyWeather(
                    hour, hourlyTemp, precipProb, translateWeatherCode(code)));
        }
        return hourlyList;
    }

    private String sendGetRequest(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);

        int status = connection.getResponseCode();
        if (status != HTTP_OK) {
            connection.disconnect();
            return null;
        }

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder response = new StringBuilder();
        String line = reader.readLine();
        while (line != null) {
            response.append(line);
            line = reader.readLine();
        }
        reader.close();
        connection.disconnect();
        return response.toString();
    }

    private String extractObjectSection(String json, String sectionKey) {
        int keyIndex = json.indexOf(sectionKey);
        if (keyIndex == -1) {
            return "";
        }
        int openBrace = json.indexOf('{', keyIndex + sectionKey.length());
        if (openBrace == -1) {
            return "";
        }
        int closeBrace = json.indexOf('}', openBrace);
        if (closeBrace == -1) {
            return "";
        }
        return json.substring(openBrace, closeBrace + 1);
    }

    private double extractNumber(String json, String key) {
        int startIndex = json.indexOf(key);
        if (startIndex == -1) {
            return 0.0;
        }
        startIndex = startIndex + key.length();
        int endIndex = startIndex;
        while (endIndex < json.length()) {
            char c = json.charAt(endIndex);
            if ((c >= '0' && c <= '9') || c == '.' || c == '-') {
                endIndex++;
            } else {
                break;
            }
        }
        if (endIndex == startIndex) {
            return 0.0;
        }
        return Double.parseDouble(json.substring(startIndex, endIndex));
    }

    private List<Double> extractDoubleArray(String json, String key) {
        int keyIndex = json.indexOf(key);
        if (keyIndex == -1) {
            return Collections.emptyList();
        }
        int startIndex = keyIndex + key.length();
        int endIndex = json.indexOf(']', startIndex);
        if (endIndex == -1) {
            return Collections.emptyList();
        }

        String arrayContent = json.substring(startIndex, endIndex).trim();
        if (arrayContent.isEmpty()) {
            return Collections.emptyList();
        }

        String[] tokens = arrayContent.split(",");
        List<Double> values = new ArrayList<>(tokens.length);
        for (String rawToken : tokens) {
            String token = rawToken.trim();
            if (token.isEmpty() || "null".equalsIgnoreCase(token)) {
                values.add(0.0);
            } else {
                try {
                    values.add(Double.parseDouble(token));
                } catch (NumberFormatException e) {
                    values.add(0.0);
                }
            }
        }
        return values;
    }

    private String translateWeatherCode(int code) {
        if (code == 0) {
            return "Clear sky";
        } else if (code >= 1 && code <= 3) {
            return "Partly cloudy";
        } else if (code >= 45 && code <= 48) {
            return "Foggy";
        } else if (code >= 51 && code <= 67) {
            return "Rain";
        } else if (code >= 71 && code <= 77) {
            return "Snow";
        } else if (code >= 80 && code <= 82) {
            return "Rain showers";
        } else if (code >= 95) {
            return "Thunderstorm";
        } else {
            return "Cloudy";
        }
    }
}