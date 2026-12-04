package use_case.weather;

import entity.City;
import entity.WeatherData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for WeatherScoreCalculator covering all scoring brackets and threshold boundaries.
 */
public class WeatherScoreCalculatorTest {

    private final WeatherScoreCalculator calculator = new WeatherScoreCalculator();

    /**
     * Verifies ideal mild, dry, calm weather receives the full score of 100.
     */
    @Test
    public void testIdealWeatherReturnsFullScoreAndOutdoorSafe() {
        WeatherData weather = new WeatherData("2026-11-30", City.TORONTO, 20.0, 0.0, 10.0, "Clear sky");
        int score = calculator.calculateScore(weather);

        Assertions.assertEquals(100, score);
        Assertions.assertTrue(calculator.isSuitableForOutdoor(score));
    }

    /**
     * Verifies moderate rain and chilly temperature reduce the score below the safe threshold.
     */
    @Test
    public void testModerateRainAndChillyTempReducesScoreBelowThreshold() {
        WeatherData weather = new WeatherData("2026-11-30", City.TORONTO, 4.2, 1.8, 21.5, "Rain");
        int score = calculator.calculateScore(weather);

        Assertions.assertEquals(45, score);
        Assertions.assertFalse(calculator.isSuitableForOutdoor(score));
    }

    /**
     * Verifies extreme freezing, heavy precipitation, and high wind clamp the score to 0.
     */
    @Test
    public void testExtremeWeatherClampsScoreAtZero() {
        WeatherData weather = new WeatherData("2026-11-30", City.OTTAWA, -10.0, 12.0, 55.0, "Snow");
        int score = calculator.calculateScore(weather);

        Assertions.assertEquals(0, score);
        Assertions.assertFalse(calculator.isSuitableForOutdoor(score));
    }

    /**
     * Verifies extreme heat and high wind penalties without precipitation.
     */
    @Test
    public void testHighHeatAndHighWindPenalties() {
        WeatherData weather = new WeatherData("2026-07-20", City.MONTREAL, 36.0, 0.0, 45.0, "Clear sky");
        int score = calculator.calculateScore(weather);

        Assertions.assertEquals(25, score);
        Assertions.assertFalse(calculator.isSuitableForOutdoor(score));
    }

    /**
     * Verifies warm temperature and moderate wind leave the score above the outdoor threshold.
     */
    @Test
    public void testWarmTempAndModerateWindStillOutdoorSafe() {
        WeatherData weather = new WeatherData("2026-07-20", City.TORONTO, 30.0, 0.0, 30.0, "Partly cloudy");
        int score = calculator.calculateScore(weather);

        Assertions.assertEquals(65, score);
        Assertions.assertTrue(calculator.isSuitableForOutdoor(score));
    }

    /**
     * Verifies exact boundary behavior around OUTDOOR_SAFE_THRESHOLD.
     */
    @Test
    public void testOutdoorSafeThresholdBoundary() {
        int threshold = WeatherScoreCalculator.OUTDOOR_SAFE_THRESHOLD;
        Assertions.assertTrue(calculator.isSuitableForOutdoor(threshold));
        Assertions.assertFalse(calculator.isSuitableForOutdoor(threshold - 1));
    }
}