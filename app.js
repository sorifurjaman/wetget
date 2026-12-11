const STORAGE_KEY = "wetget_prefs_v1";

const DEFAULT_PREFS = {
  theme: "cyan",
  is24h: false,
  unit: "C",
  lat: 23.8103,
  lon: 90.4125,
  city: "Dhaka",
};

function loadPrefs() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY));
    return { ...DEFAULT_PREFS, ...saved };
  } catch {
    return { ...DEFAULT_PREFS };
  }
}

function savePrefs(prefs) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(prefs));
  } catch {
    // Ignore storage quota / private mode errors
  }
}

const prefs = loadPrefs();
let lastWeatherData = null;

// DOM Elements
const hoursEl = document.getElementById("hours");
const minutesEl = document.getElementById("minutes");
const secondsEl = document.getElementById("seconds");
const ampmEl = document.getElementById("ampm");
const secondsBarEl = document.getElementById("seconds-bar");
const dayNameEl = document.getElementById("day-name");
const fullDateEl = document.getElementById("full-date");

const formatToggleBtn = document.getElementById("format-toggle");
const unitToggleBtn = document.getElementById("unit-toggle");
const themeDots = document.querySelectorAll(".theme-dot");

const weatherIconEl = document.getElementById("weather-icon");
const tempValueEl = document.getElementById("temp-value");
const weatherDescEl = document.getElementById("weather-desc");
const feelsLikeEl = document.getElementById("feels-like");
const humidityEl = document.getElementById("humidity");
const windSpeedEl = document.getElementById("wind-speed");
const cityNameEl = document.getElementById("city-name");
const cityForm = document.getElementById("city-form");
const cityInput = document.getElementById("city-input");
const geoBtn = document.getElementById("geo-btn");
const refreshBtn = document.getElementById("refresh-btn");

// --- Clock & Date ---
function pad(n) {
  return String(n).padStart(2, "0");
}

function updateClock() {
  const now = new Date();
  let hours = now.getHours();
  const minutes = now.getMinutes();
  const seconds = now.getSeconds();

  if (prefs.is24h) {
    hoursEl.textContent = pad(hours);
    ampmEl.classList.add("hidden");
  } else {
    const period = hours >= 12 ? "PM" : "AM";
    hours = hours % 12 || 12;
    hoursEl.textContent = pad(hours);
    ampmEl.textContent = period;
    ampmEl.classList.remove("hidden");
  }

  minutesEl.textContent = pad(minutes);
  secondsEl.textContent = pad(seconds);
  secondsBarEl.style.width = `${(seconds / 59) * 100}%`;

  dayNameEl.textContent = now.toLocaleDateString("en-US", { weekday: "long" });
  fullDateEl.textContent = now.toLocaleDateString("en-US", {
    month: "long",
    day: "numeric",
    year: "numeric",
  });
}

// --- Theme & Controls ---
function applyTheme(themeName) {
  prefs.theme = themeName;
  document.body.setAttribute("data-theme", themeName);
  themeDots.forEach((dot) => {
    dot.classList.toggle("active", dot.dataset.setTheme === themeName);
  });
  savePrefs(prefs);
}

function syncControlLabels() {
  formatToggleBtn.textContent = prefs.is24h ? "24H" : "12H";
  unitToggleBtn.textContent = `°${prefs.unit}`;
  cityNameEl.textContent = prefs.city;
}

themeDots.forEach((dot) => {
  dot.addEventListener("click", () => applyTheme(dot.dataset.setTheme));
});

formatToggleBtn.addEventListener("click", () => {
  prefs.is24h = !prefs.is24h;
  syncControlLabels();
  savePrefs(prefs);
  updateClock();
});

unitToggleBtn.addEventListener("click", () => {
  prefs.unit = prefs.unit === "C" ? "F" : "C";
  syncControlLabels();
  savePrefs(prefs);
  if (lastWeatherData) renderWeather(lastWeatherData);
});

// --- Weather Icons & WMO Codes ---
function getWeatherMeta(code, isDay = 1) {
  if (code === 0) {
    return { label: isDay ? "Clear Sky" : "Clear Night", icon: isDay ? "sun" : "moon" };
  }
  if (code === 1 || code === 2) {
    return { label: "Partly Cloudy", icon: "partly" };
  }
  if (code === 3) {
    return { label: "Overcast", icon: "cloud" };
  }
  if (code === 45 || code === 48) {
    return { label: "Foggy", icon: "fog" };
  }
  if ([51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82].includes(code)) {
    return { label: code >= 63 || code >= 81 ? "Heavy Rain" : "Light Rain", icon: "rain" };
  }
  if ([71, 73, 75, 77, 85, 86].includes(code)) {
    return { label: "Snow", icon: "snow" };
  }
  if ([95, 96, 99].includes(code)) {
    return { label: "Thunderstorm", icon: "storm" };
  }
  return { label: "Cloudy", icon: "cloud" };
}

function getNeonSvg(type) {
  const stroke = "var(--neon)";
  const icons = {
    sun: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round">
      <circle cx="32" cy="32" r="12"/>
      <path d="M32 8v6M32 50v6M8 32h6M50 32h6M15 15l4.2 4.2M44.8 44.8L49 49M49 15l-4.2 4.2M19.2 44.8L15 49"/>
    </svg>`,
    moon: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
      <path d="M44 39.5A16 16 0 0 1 24.5 20a16 16 0 1 0 19.5 19.5z"/>
    </svg>`,
    partly: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
      <circle cx="24" cy="24" r="8"/>
      <path d="M24 10v3M10 24h3M14.5 14.5l2.2 2.2M33.5 14.5l-2.2 2.2"/>
      <path d="M24 48h22a9 9 0 0 0 1-17.9A12 12 0 0 0 24 28a10 10 0 0 0 0 20z"/>
    </svg>`,
    cloud: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
      <path d="M20 46h26a10 10 0 0 0 1.4-19.9A13 13 0 0 0 22 23a11.5 11.5 0 0 0-2 23z"/>
    </svg>`,
    rain: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
      <path d="M18 40h28a9 9 0 0 0 1.2-17.9A12 12 0 0 0 23 19a10.5 10.5 0 0 0-5 21z"/>
      <path d="M23 47l-3 7M33 47l-3 7M43 47l-3 7"/>
    </svg>`,
    storm: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
      <path d="M18 38h28a9 9 0 0 0 1.2-17.9A12 12 0 0 0 23 17a10.5 10.5 0 0 0-5 21z"/>
      <path d="M34 39l-6 10h7l-4 9"/>
    </svg>`,
    fog: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round">
      <path d="M16 26h32M12 34h40M18 42h28"/>
    </svg>`,
    snow: `<svg viewBox="0 0 64 64" fill="none" stroke="${stroke}" stroke-width="3" stroke-linecap="round">
      <path d="M32 14v36M16.4 23l31.2 18M47.6 23L16.4 41"/>
    </svg>`,
  };
  return icons[type] || icons.cloud;
}

function toDisplayTemp(tempC) {
  if (prefs.unit === "F") {
    return `${Math.round((tempC * 9) / 5 + 32)}°F`;
  }
  return `${Math.round(tempC)}°C`;
}

function renderWeather(current) {
  lastWeatherData = current;
  const meta = getWeatherMeta(current.weather_code, current.is_day);

  weatherIconEl.innerHTML = getNeonSvg(meta.icon);
  tempValueEl.textContent = toDisplayTemp(current.temperature_2m);
  weatherDescEl.textContent = meta.label;
  feelsLikeEl.textContent = toDisplayTemp(current.apparent_temperature);
  humidityEl.textContent = `${Math.round(current.relative_humidity_2m)}%`;
  windSpeedEl.textContent = `${Math.round(current.wind_speed_10m)} km/h`;
}

async function fetchWeather() {
  weatherDescEl.textContent = "Updating...";
  const url =
    `https://api.open-meteo.com/v1/forecast?latitude=${prefs.lat}&longitude=${prefs.lon}` +
    `&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m` +
    `&timezone=auto`;

  try {
    const res = await fetch(url);
    if (!res.ok) throw new Error("Weather request failed");
    const data = await res.json();
    if (!data.current) throw new Error("Missing weather payload");
    renderWeather(data.current);
  } catch {
    weatherDescEl.textContent = "Offline / Unable to fetch";
    if (!weatherIconEl.innerHTML) {
      weatherIconEl.innerHTML = getNeonSvg("cloud");
    }
  }
}

async function searchCity(query) {
  const trimmed = query.trim();
  if (!trimmed) return;

  weatherDescEl.textContent = `Searching ${trimmed}...`;
  try {
    const res = await fetch(
      `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(trimmed)}&count=1&language=en&format=json`
    );
    const data = await res.json();
    if (!data.results || data.results.length === 0) {
      weatherDescEl.textContent = `City "${trimmed}" not found`;
      return;
    }
    const place = data.results[0];
    prefs.lat = place.latitude;
    prefs.lon = place.longitude;
    prefs.city = place.name;
    savePrefs(prefs);
    syncControlLabels();
    cityInput.value = "";
    await fetchWeather();
  } catch {
    weatherDescEl.textContent = "City search failed";
  }
}

cityForm.addEventListener("submit", (e) => {
  e.preventDefault();
  searchCity(cityInput.value);
});

refreshBtn.addEventListener("click", () => {
  fetchWeather();
});

geoBtn.addEventListener("click", () => {
  if (!navigator.geolocation) {
    weatherDescEl.textContent = "GPS not supported";
    return;
  }
  weatherDescEl.textContent = "Getting GPS location...";
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      prefs.lat = Number(pos.coords.latitude.toFixed(4));
      prefs.lon = Number(pos.coords.longitude.toFixed(4));
      prefs.city = "Current GPS";
      savePrefs(prefs);
      syncControlLabels();
      fetchWeather();
    },
    () => {
      weatherDescEl.textContent = "GPS permission denied";
    },
    { timeout: 8000 }
  );
});

// Initialize
applyTheme(prefs.theme);
syncControlLabels();
updateClock();
setInterval(updateClock, 1000);
fetchWeather();
setInterval(fetchWeather, 15 * 60 * 1000);
