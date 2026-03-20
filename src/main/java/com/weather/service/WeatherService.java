package com.weather.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weather.model.CurrentWeather;
import com.weather.model.ForecastItem;
import com.weather.model.ForecastResponse;

@Service
public class WeatherService {

    private static final Logger logger = LoggerFactory.getLogger(WeatherService.class);

    @Value("${weather.api.key}")
    private String apiKey;

    @Value("${weather.api.base-url}")
    private String baseUrl;

    @Value("${weather.api.units}")
    private String units;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CurrentWeather getCurrentWeather(String city) {
        String url = baseUrl + "/weather?q=" + city + "&appid=" + apiKey + "&units=" + units;
        logger.debug("Fetching current weather for city: {}", city);
        logger.debug("Request URL: {}", url.replace(apiKey, "***"));

        try {
            String response = restTemplate.getForObject(url, String.class);
            return parseCurrentWeather(response);
        } catch (HttpClientErrorException.NotFound e) {
            logger.error("City not found: {}", city);
            throw new RuntimeException("City not found: " + city);
        } catch (HttpClientErrorException.Unauthorized e) {
            logger.error("Invalid API key");
            throw new RuntimeException("Invalid API key. Please check your OpenWeatherMap API key.");
        } catch (Exception e) {
            logger.error("Error fetching weather data: {}", e.getMessage());
            throw new RuntimeException("Error fetching weather data: " + e.getMessage());
        }
    }

    public ForecastResponse get5DayForecast(String city) {
        String url = baseUrl + "/forecast?q=" + city + "&appid=" + apiKey + "&units=" + units;
        logger.debug("Fetching 5-day forecast for city: {}", city);

        try {
            String response = restTemplate.getForObject(url, String.class);
            return parseForecastResponse(response, city);
        } catch (HttpClientErrorException.NotFound e) {
            logger.error("City not found: {}", city);
            throw new RuntimeException("City not found: " + city);
        } catch (HttpClientErrorException.Unauthorized e) {
            logger.error("Invalid API key");
            throw new RuntimeException("Invalid API key. Please check your OpenWeatherMap API key.");
        } catch (Exception e) {
            logger.error("Error fetching forecast data: {}", e.getMessage());
            throw new RuntimeException("Error fetching forecast data: " + e.getMessage());
        }
    }

    private CurrentWeather parseCurrentWeather(String json) throws Exception {
        JsonNode root = objectMapper.readTree(json);
        CurrentWeather weather = new CurrentWeather();

        weather.setCity(root.path("name").asText());
        weather.setCountry(root.path("sys").path("country").asText());
        weather.setDt(root.path("dt").asLong());

        JsonNode main = root.path("main");
        weather.setTemperature(Math.round(main.path("temp").asDouble() * 10.0) / 10.0);
        weather.setFeelsLike(Math.round(main.path("feels_like").asDouble() * 10.0) / 10.0);
        weather.setTempMin(Math.round(main.path("temp_min").asDouble() * 10.0) / 10.0);
        weather.setTempMax(Math.round(main.path("temp_max").asDouble() * 10.0) / 10.0);
        weather.setHumidity(main.path("humidity").asInt());
        weather.setPressure(main.path("pressure").asInt());

        JsonNode wind = root.path("wind");
        weather.setWindSpeed(Math.round(wind.path("speed").asDouble() * 10.0) / 10.0);
        weather.setWindDeg(wind.path("deg").asInt());

        JsonNode weatherArr = root.path("weather");
        if (weatherArr.isArray() && weatherArr.size() > 0) {
            JsonNode w = weatherArr.get(0);
            weather.setDescription(capitalize(w.path("description").asText()));
            weather.setMainCondition(w.path("main").asText());
            weather.setIcon(w.path("icon").asText());
        }

        weather.setSunrise(root.path("sys").path("sunrise").asLong());
        weather.setSunset(root.path("sys").path("sunset").asLong());
        weather.setVisibility(root.path("visibility").asInt());

        return weather;
    }

    private ForecastResponse parseForecastResponse(String json, String city) throws Exception {
        JsonNode root = objectMapper.readTree(json);
        String country = root.path("city").path("country").asText();
        String cityName = root.path("city").path("name").asText();

        JsonNode list = root.path("list");
        Map<String, List<JsonNode>> dailyMap = new LinkedHashMap<>();

        // Group forecasts by date (take noon entry or first per day)
        for (JsonNode entry : list) {
            String dtTxt = entry.path("dt_txt").asText();
            String date = dtTxt.split(" ")[0];
            dailyMap.computeIfAbsent(date, k -> new ArrayList<>()).add(entry);
        }

        List<ForecastItem> forecasts = new ArrayList<>();
        int dayCount = 0;

        for (Map.Entry<String, List<JsonNode>> entry : dailyMap.entrySet()) {
            if (dayCount >= 5)
                break;
            String date = entry.getKey();
            List<JsonNode> entries = entry.getValue();

            // Prefer noon entry (12:00:00) otherwise use middle entry
            JsonNode chosen = entries.stream()
                    .filter(n -> n.path("dt_txt").asText().contains("12:00:00"))
                    .findFirst()
                    .orElse(entries.get(entries.size() / 2));

            ForecastItem item = new ForecastItem();
            item.setDate(date);

            // Calculate day of week
            LocalDate localDate = LocalDate.parse(date, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            item.setDayOfWeek(localDate.getDayOfWeek().name().substring(0, 1) +
                    localDate.getDayOfWeek().name().substring(1).toLowerCase());

            JsonNode main = chosen.path("main");
            item.setTemperature(Math.round(main.path("temp").asDouble() * 10.0) / 10.0);
            item.setHumidity(main.path("humidity").asInt());

            // Compute day min/max from all readings in that day
            double min = entries.stream().mapToDouble(n -> n.path("main").path("temp_min").asDouble()).min().orElse(0);
            double max = entries.stream().mapToDouble(n -> n.path("main").path("temp_max").asDouble()).max().orElse(0);
            item.setTempMin(Math.round(min * 10.0) / 10.0);
            item.setTempMax(Math.round(max * 10.0) / 10.0);

            JsonNode weatherArr = chosen.path("weather");
            if (weatherArr.isArray() && weatherArr.size() > 0) {
                JsonNode w = weatherArr.get(0);
                item.setDescription(capitalize(w.path("description").asText()));
                item.setMainCondition(w.path("main").asText());
                item.setIcon(w.path("icon").asText());
            }

            item.setWindSpeed(Math.round(chosen.path("wind").path("speed").asDouble() * 10.0) / 10.0);
            item.setDt(chosen.path("dt").asLong());

            forecasts.add(item);
            dayCount++;
        }

        return new ForecastResponse(cityName, country, forecasts);
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty())
            return text;
        String[] words = text.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                result.append(Character.toUpperCase(word.charAt(0)));
                result.append(word.substring(1));
                result.append(" ");
            }
        }
        return result.toString().trim();
    }
}
