package com.weather.model;

import java.util.List;

public class ForecastResponse {

    private String city;
    private String country;
    private List<ForecastItem> forecast;

    public ForecastResponse() {
    }

    public ForecastResponse(String city, String country, List<ForecastItem> forecast) {
        this.city = city;
        this.country = country;
        this.forecast = forecast;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public List<ForecastItem> getForecast() {
        return forecast;
    }

    public void setForecast(List<ForecastItem> forecast) {
        this.forecast = forecast;
    }
}
