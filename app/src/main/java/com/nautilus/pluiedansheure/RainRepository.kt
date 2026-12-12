package com.nautilus.pluiedansheure

import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.util.Base64
import androidx.annotation.Keep
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume
import androidx.core.content.edit

@Keep
data class RainForecastItem(
    val time: String,
    val rainIntensity: Int,
    val rainIntensityDescription: String,
)

@Keep
data class RainData(
    val timezone: String,
    val updateTime: String,
    val forecast: List<RainForecastItem>
)

object RainRepository {
    private fun getOrCreateJti(context: Context): String {
        val prefs = context.getSharedPreferences("rain_prefs", Context.MODE_PRIVATE)
        var jti = prefs.getString("jwt_jti", null)
        if (jti.isNullOrEmpty()) {
            jti = UUID.randomUUID().toString()
            prefs.edit { putString("jwt_jti", jti) }
        }
        return jti
    }

    fun generateJwtToken(context: Context): String {
        val headerJson = JSONObject().apply {
            put("alg", "HS256")
            put("typ", "JWT")
        }
        val header = headerJson.toString()

        val now = System.currentTimeMillis() / 1000
        val expTime = now + (7 * 24 * 60 * 60) // 1 week later

        val payloadJson = JSONObject().apply {
            put("jti", getOrCreateJti(context))
            put("iat", now)
            put("exp", expTime)
        }
        val payload = payloadJson.toString()

        val encodedHeader = Base64.encodeToString(header.toByteArray(StandardCharsets.UTF_8), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        val encodedPayload = Base64.encodeToString(payload.toByteArray(StandardCharsets.UTF_8), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

        val dataToSign = "$encodedHeader.$encodedPayload"
        val secret = BuildConfig.METEO_SECRET

        val secretKey = SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(secretKey)
        val signatureBytes = mac.doFinal(dataToSign.toByteArray(StandardCharsets.UTF_8))

        val encodedSignature = Base64.encodeToString(signatureBytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

        return "$encodedHeader.$encodedPayload.$encodedSignature"
    }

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

            val token = generateJwtToken(context)
            val urlString = "https://data-gp.meteofrance.com/wsft/nowcast/rain?lat=$lat&lon=$lon&token=$token"
            val responseStr = URL(urlString).readText()

            val json = JSONObject(responseStr)
            val timezone = json.optString("timezone", "Europe/Paris")
            val updateTime = json.optString("updated_on", "")

            val forecastArray = json.optJSONArray("forecast")
                ?: org.json.JSONArray()

            val forecastList = mutableListOf<RainForecastItem>()
            for (i in 0 until forecastArray.length()) {
                val item = forecastArray.getJSONObject(i)
                forecastList.add(
                    RainForecastItem(
                        time = item.optString("dt",  ""),
                        rainIntensity = item.optInt("rain", 0),
                        rainIntensityDescription = item.optString("desc", "")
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
