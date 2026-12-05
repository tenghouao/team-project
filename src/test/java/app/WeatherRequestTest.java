package app;

import entity.City;
import entity.DailySchedule;
import entity.WeatherData;
import interface_adapter.schedule.SchedulePresenter;
import interface_adapter.schedule.ScheduleViewModel;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.schedule.ScheduleOutputData;
import use_case.weather.WeatherInputData;
import use_case.weather.WeatherLocalDataAccessInterface;
import use_case.weather.WeatherScoreCalculator;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Covers refresh provenance using the real weather interactor and an isolated saved forecast. */
class WeatherRequestTest {
    private static final String DATE = "2026-12-07";

    @Test
    void failedRefreshKeepsSavedForecastAndLabelsSchedule() {
        WeatherData forecast = new WeatherData(DATE, City.TORONTO, 16, 0, 5, "Clear sky");
        ScheduleViewModel model = new ScheduleViewModel();
        SchedulePresenter presenter = new SchedulePresenter(model);
        AtomicInteger attempts = new AtomicInteger();
        WeatherRequest request = new WeatherRequest((city, date) -> {
            attempts.incrementAndGet();
            return null;
        }, saved(forecast), new WeatherScoreCalculator(), presenter, Runnable::run);

        request.execute(new WeatherInputData(City.TORONTO, DATE, true));

        Assertions.assertEquals(1, attempts.get());
        Assertions.assertSame(forecast, model.getState().getWeatherData());
        Assertions.assertTrue(model.getState().isLoadedFromCache());
        Assertions.assertTrue(model.getState().getWeatherErrorMessage().startsWith("Live refresh failed."));
        DailySchedule schedule = new DailySchedule(DATE, City.TORONTO, List.of(), List.of());
        presenter.prepareSuccessView(new ScheduleOutputData(schedule, 90, true, true));
        Assertions.assertEquals("Schedule uses previously saved weather.", model.getState().getWarningMessage());
    }

    @Test
    void distinguishesLiveFetchProxyCacheAndFailedRefreshWithoutSavedWeather() {
        WeatherData forecast = new WeatherData(DATE, City.TORONTO, 16, 0, 5, "Clear sky");
        ScheduleViewModel model = new ScheduleViewModel();
        SchedulePresenter presenter = new SchedulePresenter(model);
        AtomicInteger attempts = new AtomicInteger();
        WeatherRequest request = new WeatherRequest((city, date) ->
                attempts.getAndIncrement() == 0 ? forecast : null,
                saved(null), new WeatherScoreCalculator(), presenter, Runnable::run);

        request.execute(new WeatherInputData(City.TORONTO, DATE, false));
        Assertions.assertFalse(model.getState().isMemoryCachedForecast());
        request.execute(new WeatherInputData(City.TORONTO, DATE, false));
        Assertions.assertTrue(model.getState().isMemoryCachedForecast());
        Assertions.assertEquals(1, attempts.get());

        request.execute(new WeatherInputData(City.TORONTO, DATE, true));
        Assertions.assertEquals(2, attempts.get());
        Assertions.assertNull(model.getState().getWeatherData());
        Assertions.assertTrue(model.getState().getWeatherErrorMessage().startsWith("Live refresh failed."));
        DailySchedule schedule = new DailySchedule(DATE, City.TORONTO, List.of(), List.of());
        presenter.prepareSuccessView(new ScheduleOutputData(schedule, 0, false, false));
        Assertions.assertTrue(model.getState().getWarningMessage().contains("indoor-only safe mode"));
    }

    private static WeatherLocalDataAccessInterface saved(WeatherData forecast) {
        return new WeatherLocalDataAccessInterface() {
            @Override
            public WeatherData getSavedWeather(City city, String date) {
                return forecast;
            }

            @Override
            public void saveWeather(WeatherData data) {
                // Simulate a store that cannot confirm writes.
            }
        };
    }
}
