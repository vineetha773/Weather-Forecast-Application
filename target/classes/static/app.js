/**
 * WeatherScope – app.js
 * Fetches weather data from Spring Boot backend and renders it dynamically
 */

const API_BASE = '/api/weather';

// DOM Elements
const cityInput     = document.getElementById('cityInput');
const searchBtn     = document.getElementById('searchBtn');
const weatherContent = document.getElementById('weatherContent');
const welcomeScreen  = document.getElementById('welcomeScreen');
const loadingSpinner = document.getElementById('loadingSpinner');
const errorBanner    = document.getElementById('errorBanner');
const errorText      = document.getElementById('errorText');
const forecastGrid   = document.getElementById('forecastGrid');
const headerDate     = document.getElementById('headerDate');

// ── Initialise ──────────────────────────────────────────────
function init() {
    renderHeaderDate();

    // Search button click
    searchBtn.addEventListener('click', handleSearch);

    // Enter key
    cityInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') handleSearch();
    });

    // Quick city buttons
    document.querySelectorAll('.quick-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            cityInput.value = btn.dataset.city;
            handleSearch();
        });
    });
}

function renderHeaderDate() {
    const now = new Date();
    const opts = { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' };
    headerDate.textContent = now.toLocaleDateString('en-US', opts);
}

// ── Search Handler ───────────────────────────────────────────
async function handleSearch() {
    const city = cityInput.value.trim();
    if (!city) {
        showError('Please enter a city name.');
        return;
    }

    setLoading(true);
    clearError();
    hideWeatherContent();

    try {
        const [currentRes, forecastRes] = await Promise.all([
            fetchCurrentWeather(city),
            fetchForecast(city)
        ]);

        renderCurrentWeather(currentRes);
        renderForecast(forecastRes);

        welcomeScreen.classList.add('hidden');
        weatherContent.classList.remove('hidden');
    } catch (err) {
        showError(err.message || 'Something went wrong. Please try again.');
    } finally {
        setLoading(false);
    }
}

// ── API Calls ────────────────────────────────────────────────
async function fetchCurrentWeather(city) {
    const response = await fetch(`${API_BASE}/current?city=${encodeURIComponent(city)}`);
    const data = await response.json();
    if (!response.ok) {
        throw new Error(data.error || 'Failed to fetch current weather.');
    }
    return data;
}

async function fetchForecast(city) {
    const response = await fetch(`${API_BASE}/forecast?city=${encodeURIComponent(city)}`);
    const data = await response.json();
    if (!response.ok) {
        throw new Error(data.error || 'Failed to fetch forecast.');
    }
    return data;
}

// ── Render Current Weather ───────────────────────────────────
function renderCurrentWeather(data) {
    document.getElementById('cityName').textContent    = data.city;
    document.getElementById('countryName').textContent = `📍 ${data.country}`;
    document.getElementById('currentTime').textContent = formatDateTime(data.dt);
    document.getElementById('mainTemp').textContent    = Math.round(data.temperature);
    document.getElementById('feelsLike').textContent   = `Feels like ${Math.round(data.feelsLike)}°C`;
    document.getElementById('weatherDesc').textContent = data.description;
    document.getElementById('humidity').textContent    = `${data.humidity}%`;
    document.getElementById('windSpeed').textContent   = `${data.windSpeed} m/s`;
    document.getElementById('pressure').textContent    = `${data.pressure} hPa`;
    document.getElementById('visibility').textContent  = data.visibility >= 1000
        ? `${(data.visibility / 1000).toFixed(1)} km`
        : `${data.visibility} m`;
    document.getElementById('sunrise').textContent     = formatTime(data.sunrise);
    document.getElementById('sunset').textContent      = formatTime(data.sunset);

    const tempRange = document.getElementById('tempRange');
    tempRange.innerHTML = `
        <span class="temp-high">↑ ${Math.round(data.tempMax)}°C</span>
        <span class="temp-divider">|</span>
        <span class="temp-low">↓ ${Math.round(data.tempMin)}°C</span>
    `;

    const icon = document.getElementById('weatherIcon');
    icon.src = `https://openweathermap.org/img/wn/${data.icon}@2x.png`;
    icon.alt = data.description;

    // Colour the card based on condition
    applyWeatherTheme(data.mainCondition);
}

// ── Render 5-Day Forecast ────────────────────────────────────
function renderForecast(data) {
    forecastGrid.innerHTML = '';
    const today = new Date().toISOString().split('T')[0];

    data.forecast.forEach((item, index) => {
        const isToday = item.date === today;
        const dateLabel = formatDateShort(item.date);

        const card = document.createElement('div');
        card.className = 'forecast-card' + (isToday ? ' today' : '');
        card.style.animationDelay = `${index * 0.07}s`;

        card.innerHTML = `
            <div class="forecast-day">${isToday ? 'Today' : item.dayOfWeek.substring(0, 3)}</div>
            <div class="forecast-date">${dateLabel}</div>
            <img class="forecast-icon"
                 src="https://openweathermap.org/img/wn/${item.icon}@2x.png"
                 alt="${item.description}">
            <div class="forecast-desc">${item.description}</div>
            <div class="forecast-temps">
                <span class="forecast-high">${Math.round(item.tempMax)}°</span>
                <span class="forecast-temp-sep">/</span>
                <span class="forecast-low">${Math.round(item.tempMin)}°</span>
            </div>
            <div class="forecast-humidity">💧 ${item.humidity}%</div>
        `;

        forecastGrid.appendChild(card);
    });
}

// ── Weather Theme (subtle card gradient) ─────────────────────
function applyWeatherTheme(condition) {
    const card = document.getElementById('currentCard');
    const themes = {
        Clear:       'rgba(255, 200, 50, 0.06)',
        Clouds:      'rgba(150, 160, 180, 0.08)',
        Rain:        'rgba(70, 130, 200, 0.10)',
        Drizzle:     'rgba(100, 160, 220, 0.08)',
        Thunderstorm:'rgba(120, 60, 220, 0.10)',
        Snow:        'rgba(220, 240, 255, 0.10)',
        Mist:        'rgba(180, 190, 200, 0.08)',
        Fog:         'rgba(180, 190, 200, 0.08)',
        Haze:        'rgba(200, 180, 140, 0.08)',
    };
    const color = themes[condition] || 'rgba(255,255,255,0.04)';
    card.style.background = color;
}

// ── Helpers ──────────────────────────────────────────────────
function formatDateTime(unixTs) {
    if (!unixTs) return '';
    const date = new Date(unixTs * 1000);
    return date.toLocaleString('en-US', {
        weekday: 'long', hour: '2-digit', minute: '2-digit'
    });
}

function formatTime(unixTs) {
    if (!unixTs) return '--:--';
    const date = new Date(unixTs * 1000);
    return date.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' });
}

function formatDateShort(dateStr) {
    const date = new Date(dateStr + 'T00:00:00');
    return date.toLocaleDateString('en-US', { day: 'numeric', month: 'short' });
}

function setLoading(on) {
    loadingSpinner.classList.toggle('hidden', !on);
}

function showError(msg) {
    errorText.textContent = msg;
    errorBanner.classList.remove('hidden');
}

function clearError() {
    errorBanner.classList.add('hidden');
    errorText.textContent = '';
}

function hideWeatherContent() {
    weatherContent.classList.add('hidden');
}

// ── Boot ─────────────────────────────────────────────────────
init();
