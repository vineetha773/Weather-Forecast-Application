package com.weather.controller;

import com.weather.model.CurrentWeather;
import com.weather.model.ForecastResponse;
import com.weather.service.WeatherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/weather")
@CrossOrigin(origins = "*")
public class WeatherController {

    private static final Logger logger = LoggerFactory.getLogger(WeatherController.class);

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    /**
     * GET /api/weather/current?city={city}
     * Returns current weather data for the specified city
     */
    @GetMapping("/current")
    public ResponseEntity<?> getCurrentWeather(@RequestParam String city) {
        if (city == null || city.trim().isEmpty()) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "City name cannot be empty");
            return ResponseEntity.badRequest().body(error);
        }

        logger.debug("Request received for current weather: {}", city);
        try {
            CurrentWeather weather = weatherService.getCurrentWeather(city.trim());
            return ResponseEntity.ok(weather);
        } catch (RuntimeException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            logger.error("Error getting weather for {}: {}", city, e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * GET /api/weather/forecast?city={city}
     * Returns 5-day forecast data for the specified city
     */
    @GetMapping("/forecast")
    public ResponseEntity<?> getForecast(@RequestParam String city) {
        if (city == null || city.trim().isEmpty()) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "City name cannot be empty");
            return ResponseEntity.badRequest().body(error);
        }

        logger.debug("Request received for 5-day forecast: {}", city);
        try {
            ForecastResponse forecast = weatherService.get5DayForecast(city.trim());
            return ResponseEntity.ok(forecast);
        } catch (RuntimeException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            logger.error("Error getting forecast for {}: {}", city, e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * GET /api/weather/health
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> status = new HashMap<>();
        status.put("status", "UP");
        status.put("service", "Weather Forecast API");
        return ResponseEntity.ok(status);
    }
}
