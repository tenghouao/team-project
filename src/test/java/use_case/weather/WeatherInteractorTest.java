package use_case.weather;

import entity.City;
import entity.WeatherData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * Unit tests for WeatherInteractor (Use Case 6) using in-memory stub DAOs and presenter.
 */
public class WeatherInteractorTest {

    /**
     * Verifies cache-first mode returns cached weather without calling the external API.
     */
    @Test
    public void testCacheHitSkipsApiCallAndMarksLoadedFromCache() {
        WeatherData cached = new WeatherData("2026-11-30", City.TORONTO, 21.0, 0.0, 8.0, "Clear sky");
        InMemoryWeatherLocalDao localDao = new InMemoryWeatherLocalDao();
        localDao.saveWeather(cached);
        StubWeatherApiDao apiDao = new StubWeatherApiDao(null);
        CapturingWeatherPresenter presenter = new CapturingWeatherPresenter();

        WeatherInteractor interactor = new WeatherInteractor(
                apiDao, localDao, presenter, new WeatherScoreCalculator());
        interactor.execute(new WeatherInputData(City.TORONTO, "2026-11-30", false));

        Assertions.assertNull(presenter.getErrorMessage());
        Assertions.assertNotNull(presenter.getOutputData());
        Assertions.assertTrue(presenter.getOutputData().isLoadedFromCache());
        Assertions.assertEquals(100, presenter.getOutputData().getSuitabilityScore());
        Assertions.assertTrue(presenter.getOutputData().isSuitableForOutdoor());
        Assertions.assertEquals(0, apiDao.getCallCount());
    }

    /**
     * Verifies cache miss fetches from the API, persists the result locally, and succeeds.
     */
    @Test
    public void testCacheMissFetchesFromApiAndSavesLocally() {
        WeatherData live = new WeatherData("2026-11-30", City.OTTAWA, 5.0, 2.0, 15.0, "Rain");
        InMemoryWeatherLocalDao localDao = new InMemoryWeatherLocalDao();
        StubWeatherApiDao apiDao = new StubWeatherApiDao(live);
        CapturingWeatherPresenter presenter = new CapturingWeatherPresenter();

        WeatherInteractor interactor = new WeatherInteractor(
                apiDao, localDao, presenter, new WeatherScoreCalculator());
        interactor.execute(new WeatherInputData(City.OTTAWA, "2026-11-30", false));

        Assertions.assertNull(presenter.getErrorMessage());
        Assertions.assertNotNull(presenter.getOutputData());
        Assertions.assertFalse(presenter.getOutputData().isLoadedFromCache());
        Assertions.assertEquals(45, presenter.getOutputData().getSuitabilityScore());
        Assertions.assertFalse(presenter.getOutputData().isSuitableForOutdoor());
        Assertions.assertEquals(1, apiDao.getCallCount());
        Assertions.assertSame(live, localDao.getSavedWeather(City.OTTAWA, "2026-11-30"));
    }

    /**
     * Verifies forceRefresh bypasses cached weather and overwrites the local cache with live data.
     */
    @Test
    public void testForceRefreshBypassesLocalCacheAndOverwrites() {
        WeatherData stale = new WeatherData("2026-11-30", City.MONTREAL, 2.0, 8.0, 45.0, "Rain");
        WeatherData fresh = new WeatherData("2026-11-30", City.MONTREAL, 20.0, 0.0, 5.0, "Clear sky");
        InMemoryWeatherLocalDao localDao = new InMemoryWeatherLocalDao();
        localDao.saveWeather(stale);
        StubWeatherApiDao apiDao = new StubWeatherApiDao(fresh);
        CapturingWeatherPresenter presenter = new CapturingWeatherPresenter();

        WeatherInteractor interactor = new WeatherInteractor(
                apiDao, localDao, presenter, new WeatherScoreCalculator());
        interactor.execute(new WeatherInputData(City.MONTREAL, "2026-11-30", true));

        Assertions.assertNotNull(presenter.getOutputData());
        Assertions.assertFalse(presenter.getOutputData().isLoadedFromCache());
        Assertions.assertEquals(100, presenter.getOutputData().getSuitabilityScore());
        Assertions.assertEquals(1, apiDao.getCallCount());
        Assertions.assertSame(fresh, localDao.getSavedWeather(City.MONTREAL, "2026-11-30"));
    }

    /**
     * Verifies that an API failure on cache miss calls prepareFailView and saves nothing locally.
     */
    @Test
    public void testApiFailureTriggersFailView() {
        InMemoryWeatherLocalDao localDao = new InMemoryWeatherLocalDao();
        StubWeatherApiDao apiDao = new StubWeatherApiDao(null);
        CapturingWeatherPresenter presenter = new CapturingWeatherPresenter();

        WeatherInteractor interactor = new WeatherInteractor(
                apiDao, localDao, presenter, new WeatherScoreCalculator());
        interactor.execute(new WeatherInputData(City.TORONTO, "2026-11-30", false));

        Assertions.assertNull(presenter.getOutputData());
        Assertions.assertNotNull(presenter.getErrorMessage());
        Assertions.assertTrue(presenter.getErrorMessage().contains("Unable to fetch weather"));
        Assertions.assertNull(localDao.getSavedWeather(City.TORONTO, "2026-11-30"));
    }

    /**
     * Verifies null inputData, null city, and blank date each trigger prepareFailView.
     */
    @Test
    public void testNullAndInvalidInputTriggersFailView() {
        InMemoryWeatherLocalDao localDao = new InMemoryWeatherLocalDao();
        StubWeatherApiDao apiDao = new StubWeatherApiDao(null);
        CapturingWeatherPresenter presenter = new CapturingWeatherPresenter();
        WeatherInteractor interactor = new WeatherInteractor(
                apiDao, localDao, presenter, new WeatherScoreCalculator());

        interactor.execute(null);
        Assertions.assertEquals("Weather request cannot be null.", presenter.getErrorMessage());

        interactor.execute(new WeatherInputData(null, "2026-11-30", false));
        Assertions.assertEquals(
                "City and date are required to check weather.", presenter.getErrorMessage());

        interactor.execute(new WeatherInputData(City.TORONTO, "   ", false));
        Assertions.assertEquals(
                "City and date are required to check weather.", presenter.getErrorMessage());
    }

    private static final class InMemoryWeatherLocalDao implements WeatherLocalDataAccessInterface {
        private final Map<String, WeatherData> store = new HashMap<>();

        @Override
        public WeatherData getSavedWeather(City city, String date) {
            return store.get(city.name() + "_" + date);
        }

        @Override
        public void saveWeather(WeatherData weatherData) {
            store.put(weatherData.getCity().name() + "_" + weatherData.getDate(), weatherData);
        }
    }

    private static final class StubWeatherApiDao implements WeatherApiDataAccessInterface {
        private final WeatherData response;
        private int callCount;

        private StubWeatherApiDao(WeatherData response) {
            this.response = response;
        }

        private int getCallCount() {
            return callCount;
        }

        @Override
        public WeatherData fetchWeatherFromApi(City city, String date) {
            callCount++;
            return response;
        }
    }

    private static final class CapturingWeatherPresenter implements WeatherOutputBoundary {
        private WeatherOutputData outputData;
        private String errorMessage;

        @Override
        public void prepareSuccessView(WeatherOutputData data) {
            this.outputData = data;
            this.errorMessage = null;
        }

        @Override
        public void prepareFailView(String error) {
            this.outputData = null;
            this.errorMessage = error;
        }

        private WeatherOutputData getOutputData() {
            return outputData;
        }

        private String getErrorMessage() {
            return errorMessage;
        }
    }
}