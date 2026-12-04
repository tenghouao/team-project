package app;

import data_access.CachingWeatherApiProxy;
import interface_adapter.schedule.SchedulePresenter;
import use_case.weather.WeatherApiDataAccessInterface;
import use_case.weather.WeatherInputBoundary;
import use_case.weather.WeatherInputData;
import use_case.weather.WeatherInteractor;
import use_case.weather.WeatherLocalDataAccessInterface;
import use_case.weather.WeatherOutputBoundary;
import use_case.weather.WeatherOutputData;
import use_case.weather.WeatherScoreCalculator;

import java.util.concurrent.Executor;

/** Composes the existing weather use case with a saved-only retry after a failed live refresh. */
final class WeatherRequest implements WeatherInputBoundary {
    private final WeatherLocalDataAccessInterface saved;
    private final CachingWeatherApiProxy proxy;
    private final WeatherScoreCalculator calculator;
    private final SchedulePresenter presenter;
    private final Executor presentation;
    private boolean liveFetch;

    WeatherRequest(WeatherApiDataAccessInterface api, WeatherLocalDataAccessInterface saved,
                   WeatherScoreCalculator calculator, SchedulePresenter presenter, Executor presentation) {
        this.saved = saved;
        this.calculator = calculator;
        this.presenter = presenter;
        this.presentation = presentation;
        proxy = new CachingWeatherApiProxy((city, date) -> {
            liveFetch = true;
            return api.fetchWeatherFromApi(city, date);
        });
    }

    @Override
    public void execute(WeatherInputData input) {
        liveFetch = false;
        if (input.isForceRefresh()) {
            proxy.clearCache();
        }
        new WeatherInteractor(proxy, saved, new WeatherOutputBoundary() {
            @Override
            public void prepareSuccessView(WeatherOutputData output) {
                publish(output, null, !liveFetch && !output.isLoadedFromCache());
            }

            @Override
            public void prepareFailView(String message) {
                if (input.isForceRefresh()) {
                    loadSaved(input, "Live refresh failed. " + message);
                } else {
                    presentation.execute(() -> presenter.prepareWeatherFailure(message));
                }
            }
        }, calculator).execute(input);
    }

    private void loadSaved(WeatherInputData input, String failure) {
        WeatherInputData cached = new WeatherInputData(input.getCity(), input.getDate(), false);
        new WeatherInteractor((city, date) -> null, saved, new WeatherOutputBoundary() {
            @Override
            public void prepareSuccessView(WeatherOutputData output) {
                publish(output, failure, false);
            }

            @Override
            public void prepareFailView(String message) {
                presentation.execute(() -> presenter.prepareWeatherFailure(failure));
            }
        }, calculator).execute(cached);
    }

    private void publish(WeatherOutputData output, String failure, boolean memoryCache) {
        presentation.execute(() -> presenter.prepareWeatherResult(output, failure, memoryCache));
    }
}
