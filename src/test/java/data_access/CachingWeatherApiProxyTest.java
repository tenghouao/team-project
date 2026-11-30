package data_access;

import entity.City;
import entity.WeatherData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import use_case.weather.WeatherApiDataAccessInterface;

/**
 * Unit tests for CachingWeatherApiProxy verifying the Proxy design pattern behavior.
 */
public class CachingWeatherApiProxyTest {

    /**
     * Verifies that repeated requests within the TTL return cached data without
     * invoking the underlying API DAO a second time.
     */
    @Test
    public void testCacheHitWithinTtlAvoidsSecondApiCall() {
        WeatherData sample = new WeatherData("2026-11-30", City.TORONTO, 18.0, 0.0, 10.0, "Clear sky");
        StubWeatherApiDao stubDao = new StubWeatherApiDao(sample);
        MutableClock clock = new MutableClock(1000L);
        CachingWeatherApiProxy proxy = new CachingWeatherApiProxy(stubDao, 60_000L, clock::getTime);

        WeatherData first = proxy.fetchWeatherFromApi(City.TORONTO, "2026-11-30");
        clock.advance(30_000L);
        WeatherData second = proxy.fetchWeatherFromApi(City.TORONTO, "2026-11-30");

        Assertions.assertSame(sample, first);
        Assertions.assertSame(sample, second);
        Assertions.assertEquals(1, stubDao.getCallCount());
        Assertions.assertEquals(1, proxy.getCacheSize());
    }

    /**
     * Verifies that once the TTL expires, the proxy delegates to the real API DAO again
     * and replaces the stale entry with fresh data.
     */
    @Test
    public void testCacheExpiresAfterTtlFetchesFreshData() {
        WeatherData initial = new WeatherData("2026-11-30", City.TORONTO, 12.0, 0.0, 8.0, "Clear sky");
        WeatherData updated = new WeatherData("2026-11-30", City.TORONTO, 16.0, 1.0, 12.0, "Partly cloudy");
        StubWeatherApiDao stubDao = new StubWeatherApiDao(initial);
        MutableClock clock = new MutableClock(1000L);
        CachingWeatherApiProxy proxy = new CachingWeatherApiProxy(stubDao, 60_000L, clock::getTime);

        WeatherData first = proxy.fetchWeatherFromApi(City.TORONTO, "2026-11-30");
        stubDao.setNextResponse(updated);
        clock.advance(60_000L);
        WeatherData second = proxy.fetchWeatherFromApi(City.TORONTO, "2026-11-30");

        Assertions.assertEquals(12.0, first.getTemperature());
        Assertions.assertEquals(16.0, second.getTemperature());
        Assertions.assertEquals(2, stubDao.getCallCount());
    }

    /**
     * Verifies that failed API calls returning null are not cached, so subsequent calls retry.
     */
    @Test
    public void testNullApiResponseIsNotCached() {
        StubWeatherApiDao stubDao = new StubWeatherApiDao(null);
        MutableClock clock = new MutableClock(1000L);
        CachingWeatherApiProxy proxy = new CachingWeatherApiProxy(stubDao, 60_000L, clock::getTime);

        Assertions.assertNull(proxy.fetchWeatherFromApi(City.TORONTO, "2026-11-30"));
        Assertions.assertEquals(0, proxy.getCacheSize());

        WeatherData recovered = new WeatherData("2026-11-30", City.TORONTO, 20.0, 0.0, 5.0, "Clear sky");
        stubDao.setNextResponse(recovered);
        WeatherData retry = proxy.fetchWeatherFromApi(City.TORONTO, "2026-11-30");

        Assertions.assertSame(recovered, retry);
        Assertions.assertEquals(2, stubDao.getCallCount());
        Assertions.assertEquals(1, proxy.getCacheSize());
    }

    /**
     * Verifies that null city or null date inputs return null without invoking the real API DAO.
     */
    @Test
    public void testInvalidInputReturnsNullWithoutCallingApi() {
        StubWeatherApiDao stubDao = new StubWeatherApiDao(
                new WeatherData("2026-11-30", City.TORONTO, 20.0, 0.0, 5.0, "Clear sky"));
        CachingWeatherApiProxy proxy = new CachingWeatherApiProxy(stubDao);

        Assertions.assertNull(proxy.fetchWeatherFromApi(null, "2026-11-30"));
        Assertions.assertNull(proxy.fetchWeatherFromApi(City.TORONTO, null));
        Assertions.assertEquals(0, stubDao.getCallCount());
    }

    /**
     * Verifies that clearing the proxy cache resets size to zero and triggers a fresh API fetch.
     */
    @Test
    public void testClearCacheForcesFreshApiCall() {
        WeatherData sample = new WeatherData("2026-11-30", City.MONTREAL, 15.0, 0.0, 10.0, "Clear sky");
        StubWeatherApiDao stubDao = new StubWeatherApiDao(sample);
        CachingWeatherApiProxy proxy = new CachingWeatherApiProxy(stubDao);

        proxy.fetchWeatherFromApi(City.MONTREAL, "2026-11-30");
        proxy.clearCache();
        Assertions.assertEquals(0, proxy.getCacheSize());

        proxy.fetchWeatherFromApi(City.MONTREAL, "2026-11-30");
        Assertions.assertEquals(2, stubDao.getCallCount());
    }

    private static final class StubWeatherApiDao implements WeatherApiDataAccessInterface {
        private WeatherData nextResponse;
        private int callCount;

        private StubWeatherApiDao(WeatherData initialResponse) {
            this.nextResponse = initialResponse;
        }

        private void setNextResponse(WeatherData nextResponse) {
            this.nextResponse = nextResponse;
        }

        private int getCallCount() {
            return callCount;
        }

        @Override
        public WeatherData fetchWeatherFromApi(City city, String date) {
            callCount++;
            return nextResponse;
        }
    }

    private static final class MutableClock {
        private long currentTime;

        private MutableClock(long startTime) {
            this.currentTime = startTime;
        }

        private long getTime() {
            return currentTime;
        }

        private void advance(long millis) {
            this.currentTime += millis;
        }
    }
}