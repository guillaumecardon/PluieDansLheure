package com.example.nemopluie

import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import kotlin.coroutines.resume

data class RainForecastItem(
    val time: String,
    val rainIntensity: Int,
    val rainIntensityDescription: String
)

data class RainData(
    val timezone: String,
    val updateTime: String,
    val forecast: List<RainForecastItem>
)

object RainRepository {
    private const val API_TOKEN = "__Wj7dVSTjV9YGu1guveLyDq0g7S7TfTjaHBTPTpO0kj8__"

    suspend fun fetchRainData(context: Context): RainData? = withContext(Dispatchers.IO) {
        try {
            var lat = 49.3
            var lon = 2.4

            val hasFine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

            if (hasFine || hasCoarse) {
                try {
                    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                    val location: Location? = suspendCancellableCoroutine { continuation ->
                        fusedLocationClient.lastLocation
                            .addOnSuccessListener { loc -> continuation.resume(loc) }
                            .addOnFailureListener { continuation.resume(null) }
                    }
                    if (location != null) {
                        lat = location.latitude
                        lon = location.longitude
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            val urlString = "https://webservice.meteofrance.com/v3/rain?lat=$lat&lon=$lon&token=$API_TOKEN"
            val responseStr = URL(urlString).readText()

            val json = JSONObject(responseStr)
            val properties = json.getJSONObject("properties")
            val timezone = properties.optString("timezone", "Europe/Paris")
            val updateTime = json.optString("update_time", "")
            val forecastArray = properties.getJSONArray("forecast")

            val forecastList = mutableListOf<RainForecastItem>()
            for (i in 0 until forecastArray.length()) {
                val item = forecastArray.getJSONObject(i)
                forecastList.add(
                    RainForecastItem(
                        time = item.getString("time"),
                        rainIntensity = item.getInt("rain_intensity"),
                        rainIntensityDescription = item.optString("rain_intensity_description", "")
                    )
                )
            }

            RainData(timezone = timezone, updateTime = updateTime, forecast = forecastList)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
