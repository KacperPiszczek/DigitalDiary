package com.example.digitaldiary.utils

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.digitaldiary.model.Entry
import com.example.digitaldiary.GeofenceBroadcastReceiver
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import androidx.core.content.ContextCompat
import android.util.Log

class GeofenceHelper(private val context: Context) {

    companion object {
        private const val GEOFENCE_RADIUS = 1000f
        private const val MAX_GEOFENCES = 100
    }

    private val geofencingClient: GeofencingClient =
        LocationServices.getGeofencingClient(context)

    private val geofencePendingIntent: PendingIntent by lazy {

        val intent = Intent(
            context,
            GeofenceBroadcastReceiver::class.java
        )

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }

        PendingIntent.getBroadcast(
            context,
            0,
            intent,
            flags
        )
    }


    fun registerGeofences(
        entries: List<Entry>,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        Log.d("GeofenceTrace", "GeofenceHelper.registerGeofences() started")
        if (!hasRequiredPermissions()) {
            onError(SecurityException("Location permissions are missing."))
            return
        }

        val entriesWithLocation = entries.mapNotNull { entry ->
            val latitude = entry.latitude
            val longitude = entry.longitude

            if (
                entry.id.isNotBlank() &&
                latitude != null &&
                longitude != null &&
                latitude in -90.0..90.0 &&
                longitude in -180.0..180.0
            ) {
                Triple(entry, latitude, longitude)
            } else {
                null
            }
        }.take(MAX_GEOFENCES)

        val geofences = entriesWithLocation.map { (entry, latitude, longitude) ->
            Geofence.Builder()
                .setRequestId(entry.id)
                .setCircularRegion(
                    latitude,
                    longitude,
                    GEOFENCE_RADIUS
                )
                .setTransitionTypes(
                    Geofence.GEOFENCE_TRANSITION_ENTER or
                            Geofence.GEOFENCE_TRANSITION_EXIT
                )
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setNotificationResponsiveness(60_000)
                .build()
        }

        Log.d(
            "DiaryGeofence",
            "Replacing geofences. New count: ${geofences.size}"
        )

        try {
            Log.d("GeofenceTrace", "Requesting removal of previous geofences")
            geofencingClient.removeGeofences(geofencePendingIntent)
                .addOnSuccessListener {
                    Log.d("DiaryGeofence", "Previous geofences removed")

                    if (geofences.isEmpty()) {
                        onSuccess()
                        return@addOnSuccessListener
                    }

                    val request = GeofencingRequest.Builder()
                        .setInitialTrigger(
                            GeofencingRequest.INITIAL_TRIGGER_ENTER
                        )
                        .addGeofences(geofences)
                        .build()

                    try {
                        geofencingClient.addGeofences(
                            request,
                            geofencePendingIntent
                        )
                            .addOnSuccessListener {
                                entriesWithLocation.forEach { (entry, latitude, longitude) ->
                                    Log.d(
                                        "DiaryGeofence",
                                        "Registered ${entry.id}: $latitude, $longitude"
                                    )
                                }

                                Log.d(
                                    "DiaryGeofence",
                                    "Successfully registered ${geofences.size} geofences"
                                )
                                onSuccess()
                            }
                            .addOnFailureListener { exception ->
                                Log.e(
                                    "DiaryGeofence",
                                    "Failed to add geofences",
                                    exception
                                )
                                onError(exception)
                            }
                    } catch (e: SecurityException) {
                        onError(e)
                    }
                }
                .addOnFailureListener { exception ->
                    Log.e(
                        "DiaryGeofence",
                        "Failed to remove previous geofences",
                        exception
                    )
                    onError(exception)
                }
        } catch (e: SecurityException) {
            onError(e)
        }
    }


    fun removeGeofences(
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        geofencingClient.removeGeofences(
            geofencePendingIntent
        )
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    private fun hasRequiredPermissions(): Boolean {

        val fineLocationGranted =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted) {
            return false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            val backgroundLocationGranted =
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            if (!backgroundLocationGranted) {
                return false
            }
        }

        return true
    }
}