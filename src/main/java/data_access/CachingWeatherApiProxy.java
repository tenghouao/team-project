package data_access;

import entity.City;
import entity.WeatherData;
import use_case.weather.WeatherApiDataAccessInterface;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Caching Proxy for WeatherApiDataAccessInterface (Proxy Design Pattern).
 * Wraps a real weather API DAO and caches successful responses in memory for a
 * configurable time-to-live (TTL) to prevent redundant external API requests
 * and protect against rate limiting, without requiring any changes to Use Case classes.
 */
public class CachingWeatherApiProxy implements WeatherApiDataAccessInterface {

    /** Default in-memory cache lifetime: 5 minutes in milliseconds. */
    public static final long DEFAULT_TTL_MILLIS = 5 * 60 * 1000L;

    private final WeatherApiDataAccessInterface realWeatherApiDao;
    private final long ttlMillis;
    private final LongSupplier clock;
    private final Map<String, CacheEntry> cache;

    /**
     * Constructs a CachingWeatherApiProxy with the default 5-minute TTL.
     *
     * @param realWeatherApiDao the underlying real weather API DAO to delegate cache misses to
     */
    public CachingWeatherApiProxy(WeatherApiDataAccessInterface realWeatherApiDao) {
        this(realWeatherApiDao, DEFAULT_TTL_MILLIS, System::currentTimeMillis);
    }

    /**
     * Constructs a CachingWeatherApiProxy with a custom TTL and clock source.
     * Useful for customizing cache duration and running deterministic unit tests.
     *
     * @param realWeatherApiDao the underlying real weather API DAO to delegate cache misses to
     * @param ttlMillis         cache time-to-live in milliseconds
     * @param clock             supplier returning the current timestamp in milliseconds
     */
    public CachingWeatherApiProxy(WeatherApiDataAccessInterface realWeatherApiDao,
                                  long ttlMillis,
                                  LongSupplier clock) {
        this.realWeatherApiDao = realWeatherApiDao;
        this.ttlMillis = ttlMillis;
        this.clock = clock;
        this.cache = new HashMap<>();
    }

    /**
     * Returns cached weather data if a fresh entry exists within TTL; otherwise delegates
     * to the underlying real API DAO and caches non-null results.
     *
     * @param city the target city
     * @param date the target date in YYYY-MM-DD format
     * @return the fetched or cached WeatherData, or null if invalid input or API call failed
     */
    @Override
    public WeatherData fetchWeatherFromApi(City city, String date) {
        if (city == null || date == null) {
            return null;
        }

        String cacheKey = city.name() + "_" + date;
        long now = clock.getAsLong();

        CacheEntry entry = cache.get(cacheKey);
        if (entry != null && (now - entry.cachedAtMillis) < ttlMillis) {
            return entry.weatherData;
        }

        WeatherData freshWeather = realWeatherApiDao.fetchWeatherFromApi(city, date);
        if (freshWeather != null) {
            cache.put(cacheKey, new CacheEntry(freshWeather, now));
        }
        return freshWeather;
    }

    /**
     * Clears all entries from the in-memory proxy cache.
     */
    public void clearCache() {
        cache.clear();
    }

    /**
     * Returns the current number of entries stored in the in-memory proxy cache.
     *
     * @return the number of cached entries
     */
    public int getCacheSize() {
        return cache.size();
    }

    /**
     * Internal value holder pairing a WeatherData object with the timestamp it was cached.
     */
    private static final class CacheEntry {
        private final WeatherData weatherData;
        private final long cachedAtMillis;

        private CacheEntry(WeatherData weatherData, long cachedAtMillis) {
            this.weatherData = weatherData;
            this.cachedAtMillis = cachedAtMillis;
        }
    }
}