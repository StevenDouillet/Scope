package com.scope.weather.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API météo. La position n'est ni enregistrée ni journalisée. */
@RestController
@RequestMapping("/api/v1/weather")
@Tag(name = "Météo", description = "Prévisions Open-Meteo")
class WeatherController {

    private final WeatherService weatherService;

    WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping
    @Operation(summary = "Prévision pour une position",
            description = "Conditions actuelles, heure par heure et 7 jours. 502 si Open-Meteo est indisponible.")
    ForecastResponse forecast(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lon) {
        return weatherService.forecast(lat, lon);
    }

    @ExceptionHandler(WeatherUnavailableException.class)
    ProblemDetail unavailable() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "Le service météo ne répond pas pour le moment.");
        problem.setTitle("Météo indisponible");
        return problem;
    }
}
