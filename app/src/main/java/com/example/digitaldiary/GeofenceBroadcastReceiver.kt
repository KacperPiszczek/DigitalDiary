package com.example.digitaldiary

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.atomic.AtomicInteger
import android.util.Log

class GeofenceBroadcastReceiver : android.content.BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "diary_location_channel"
        private const val CHANNEL_NAME = "Diary location reminders"
    }

    override fun onReceive(context: Context, intent: Intent) {

        Log.d("GeofenceTrace", "BROADCAST RECEIVER WAS INVOKED")

        val geofencingEvent = GeofencingEvent.fromIntent(intent)

        if (geofencingEvent == null) {
            Log.e("DiaryGeofence", "GeofencingEvent is NULL")
            return
        }

        if (geofencingEvent.hasError()) {
            Log.e(
                "DiaryGeofence",
                "GeofencingEvent has error: ${geofencingEvent.errorCode}"
            )
            return
        }

        Log.d("DiaryGeofence", "Event successfully parsed")

        val transition = geofencingEvent.geofenceTransition

        Log.d(
            "DiaryGeofence",
            "Transition detected: ${
                when (transition) {
                    Geofence.GEOFENCE_TRANSITION_ENTER -> "ENTER"
                    Geofence.GEOFENCE_TRANSITION_EXIT -> "EXIT"
                    else -> "UNKNOWN ($transition)"
                }
            }"
        )

        val triggeringGeofences = geofencingEvent.triggeringGeofences

        if (triggeringGeofences == null) {
            Log.e("DiaryGeofence", "Triggering geofences are NULL")
            return
        }

        Log.d(
            "DiaryGeofence",
            "Triggered geofence IDs: ${triggeringGeofences.map { it.requestId }}"
        )

        if (transition != Geofence.GEOFENCE_TRANSITION_ENTER) {
            Log.d("DiaryGeofence", "Not an ENTER event. Ignoring.")
            return
        }

        val entryIds = triggeringGeofences.map { it.requestId }

        if (entryIds.isEmpty()) {
            Log.e("DiaryGeofence", "No entry IDs found")
            return
        }

        val pendingResult = goAsync()

        val remaining = AtomicInteger(entryIds.size)

        entryIds.forEach { entryId ->

            Log.d(
                "DiaryGeofence",
                "Fetching Firestore entry: $entryId"
            )

            FirebaseFirestore.getInstance()
                .collection("entries")
                .document(entryId)
                .get()
                .addOnCompleteListener { task ->

                    try {

                        if (task.isSuccessful) {

                            val document = task.result

                            if (document != null && document.exists()) {

                                val title =
                                    document.getString("title")
                                        ?: "Untitled entry"

                                val placeName =
                                    document.getString("placeName")
                                        ?: "A saved diary location"

                                Log.d(
                                    "DiaryGeofence",
                                    "Firestore entry found: $title"
                                )

                                showNotification(
                                    context,
                                    entryId,
                                    title,
                                    placeName
                                )

                            } else {
                                Log.e(
                                    "DiaryGeofence",
                                    "Firestore document does not exist: $entryId"
                                )
                            }

                        } else {
                            Log.e(
                                "DiaryGeofence",
                                "Firestore request failed for $entryId",
                                task.exception
                            )
                        }

                    } finally {

                        if (remaining.decrementAndGet() == 0) {
                            Log.d(
                                "DiaryGeofence",
                                "All Firestore requests completed"
                            )
                            pendingResult.finish()
                        }
                    }
                }
        }
    }

    private fun showNotification(
        context: Context,
        entryId: String,
        entryTitle: String,
        placeName: String
    ) {
        Log.d(
            "DiaryGeofence",
            "Attempting notification for: $entryTitle"
        )

        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(
                "DiaryGeofence",
                "Notification permission is missing"
            )
            return
        }

        val notificationManager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            )

            notificationManager.createNotificationChannel(channel)
            Log.d("DiaryGeofence", "Notification channel created")
        }

        val openAppIntent = Intent(
            context,
            MainActivity::class.java
        )

        openAppIntent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP

        val contentIntent = PendingIntent.getActivity(
            context,
            entryId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("You're near a diary entry!")
            .setContentText("$entryTitle - $placeName")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "You're within approximately 1 km of " +
                                "\"$entryTitle\" at $placeName."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        Log.d(
            "DiaryGeofence",
            "Showing notification for entry: $entryTitle"
        )
        notificationManager.notify(
            entryId.hashCode(),
            notification
        )
        Log.d(
            "DiaryGeofence",
            "Notification successfully submitted: $entryTitle"
        )
    }
}