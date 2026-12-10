package com.example.data.weather

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.Manifest
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.core.security.ApiServiceProvider
import com.example.core.security.SecureCredentialStore
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

sealed interface WeatherState {
    data object Loading : WeatherState
    data class Available(
        val temperatureC: Int,
        val condition: String,
        val locationLabel: String,
        val windKmh: Int,
        val isDay: Boolean
    ) : WeatherState
    data class Unavailable(
        val reason: String,
        val requiresLocationPermission: Boolean = false
    ) : WeatherState
}

data class OpenMeteoResponse(
    val current: OpenMeteoCurrent?
)

data class OpenMeteoCurrent(
    @Json(name = "temperature_2m") val temperature2m: Double?,
    @Json(name = "weather_code") val weatherCode: Int?,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double?,
    @Json(name = "is_day") val isDay: Int?
)

data class OpenWeatherResponse(
    val name: String?,
    val main: OpenWeatherMain?,
    val weather: List<OpenWeatherDesc>?,
    val wind: OpenWeatherWind?
)

data class OpenWeatherMain(val temp: Double?)
data class OpenWeatherDesc(val main: String?, val description: String?)
data class OpenWeatherWind(val speed: Double?)

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "temperature_2m,weather_code,wind_speed_10m,is_day"
    ): OpenMeteoResponse
}

interface OpenWeatherApi {
    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): OpenWeatherResponse
}

class WeatherRepository(
    private val context: Context,
    private val credentialStore: SecureCredentialStore
) {
    companion object {
        private const val TAG = "WeatherRepository"
    }

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val openMeteoApi: OpenMeteoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoApi::class.java)
    }

    private val openWeatherApi: OpenWeatherApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenWeatherApi::class.java)
    }

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    private suspend fun getDeviceCoordinates(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val fused = LocationServices.getFusedLocationProviderClient(context)
        return withTimeoutOrNull(4500L) {
            suspendCancellableCoroutine { cont ->
                fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            cont.resume(loc.latitude to loc.longitude)
                        } else {
                            fused.lastLocation
                                .addOnSuccessListener { last ->
                                    cont.resume(last?.let { it.latitude to it.longitude })
                                }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }
                    .addOnFailureListener { cont.resume(null) }
            }
        }
    }

    suspend fun fetchLiveWeather(): WeatherState = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) {
            return@withContext WeatherState.Unavailable(
                reason = "Location needed",
                requiresLocationPermission = true
            )
        }

        val coords = getDeviceCoordinates()
            ?: return@withContext WeatherState.Unavailable(
                reason = "GPS unavailable",
                requiresLocationPermission = false
            )

        val (lat, lon) = coords
        val customOwmKey = credentialStore.getCredential(ApiServiceProvider.WEATHER_OPENWEATHER)

        try {
            if (!customOwmKey.isNullOrBlank()) {
                val res = openWeatherApi.getCurrentWeather(lat, lon, customOwmKey)
                val temp = res.main?.temp?.roundToInt()
                if (temp != null) {
                    val desc = res.weather?.firstOrNull()?.main ?: "Clear"
                    val windKmh = ((res.wind?.speed ?: 0.0) * 3.6).roundToInt()
                    return@withContext WeatherState.Available(
                        temperatureC = temp,
                        condition = desc,
                        locationLabel = res.name ?: "Local",
                        windKmh = windKmh,
                        isDay = true
                    )
                }
            }

            val meteo = openMeteoApi.getForecast(lat, lon)
            val current = meteo.current
            if (current?.temperature2m != null) {
                return@withContext WeatherState.Available(
                    temperatureC = current.temperature2m.roundToInt(),
                    condition = mapWmoCode(current.weatherCode ?: 0),
                    locationLabel = String.format("%.2f°, %.2f°", lat, lon),
                    windKmh = (current.windSpeed10m ?: 0.0).roundToInt(),
                    isDay = (current.isDay ?: 1) == 1
                )
            }
            WeatherState.Unavailable("Service unavailable")
        } catch (e: Exception) {
            Log.w(TAG, "Weather fetch failed: ${e.message}")
            WeatherState.Unavailable("Offline / Unavailable")
        }
    }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 61, 63, 65 -> "Rainy"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Mild"
    }
}
