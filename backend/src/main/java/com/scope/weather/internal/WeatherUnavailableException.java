package com.scope.weather.internal;

/** Open-Meteo n'a pas répondu, trop lentement ou avec une réponse inexploitable. */
class WeatherUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    WeatherUnavailableException(Throwable cause) {
        super("Prévision météo indisponible", cause);
    }
}
