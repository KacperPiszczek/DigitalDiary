package com.example.digitaldiary.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale
import android.os.Handler

data class LocationResult(
    val latitude: Double,
    val longitude: Double,
    val placeName: String?
)

class LocationHelper(private val context: Context) {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val mainHandler = Handler(Looper.getMainLooper())
    fun getCurrentLocation(
        onSuccess: (LocationResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val hasFinePermission =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val hasCoarsePermission =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasFinePermission && !hasCoarsePermission) {
            onError("Location permission has not been granted.")
            return
        }

        val provider = when {
            hasFinePermission &&
                    locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                LocationManager.GPS_PROVIDER

            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                LocationManager.NETWORK_PROVIDER

            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                LocationManager.GPS_PROVIDER

            else -> null
        }

        if (provider == null) {
            onError("Please enable location services on your device.")
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

                locationManager.getCurrentLocation(
                    provider,
                    null,
                    mainHandler::post
                ) { location ->

                    if (location != null) {
                        resolvePlaceName(location, onSuccess, onError)
                    } else {
                        onError("Could not obtain your current location.")
                    }
                }

            } else {

                @Suppress("DEPRECATION")
                locationManager.requestSingleUpdate(
                    provider,
                    object : LocationListener {

                        override fun onLocationChanged(location: Location) {
                            resolvePlaceName(location, onSuccess, onError)
                        }
                    },
                    Looper.getMainLooper()
                )
            }

        } catch (e: SecurityException) {
            onError("Location permission is missing.")
        }
    }

    private fun resolvePlaceName(
        location: Location,
        onSuccess: (LocationResult) -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            var placeName: String? = null

            try {
                if (Geocoder.isPresent()) {
                    @Suppress("DEPRECATION")
                    val addresses = Geocoder(
                        context,
                        Locale.getDefault()
                    ).getFromLocation(
                        location.latitude,
                        location.longitude,
                        1
                    )

                    placeName = addresses?.firstOrNull()?.getAddressLine(0)
                }
            } catch (_: Exception) {
            }

            val result = LocationResult(
                latitude = location.latitude,
                longitude = location.longitude,
                placeName = placeName
            )

            mainHandler.post {
                onSuccess(result)
            }

        }.start()
    }
}