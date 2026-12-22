package com.example.digitaldiary

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.digitaldiary.adapters.EntryAdapter
import com.example.digitaldiary.data.EntryRepository
import com.example.digitaldiary.model.Entry
import com.example.digitaldiary.utils.GeofenceHelper

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PIN_VERIFIED = "pin_verified"
    }

    private val entryDetailsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadEntries()
            }
        }
    private lateinit var repository: EntryRepository
    private lateinit var recyclerView: RecyclerView
    private lateinit var entryAdapter: EntryAdapter
    private lateinit var geofenceHelper: GeofenceHelper

    private var waitingForBackgroundPermission = false

    private var latestEntries: List<Entry> = emptyList()
    private var entriesLoaded = false

    private val foregroundLocationLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fineGranted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

            if (fineGranted) {
                requestBackgroundLocationPermission()
            } else {
                Toast.makeText(
                    this,
                    "Precise location permission is required for geofencing.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val backgroundLocationLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                registerLatestEntriesIfReady()
            } else {
                Toast.makeText(
                    this,
                    "Background location permission was denied. Geofencing is disabled.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (!granted) {
                Toast.makeText(
                    this,
                    "Notifications are disabled. You can enable them in app settings.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val addEntryLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadEntries()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pinVerified = intent.getBooleanExtra(
            EXTRA_PIN_VERIFIED,
            false
        )

        if (!pinVerified) {
            startActivity(Intent(this, PinActivity::class.java))
            finish()
            return
        }

        Log.d("GeofenceTrace", "MainActivity started")

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        repository = EntryRepository()
        geofenceHelper = GeofenceHelper(this)

        recyclerView = findViewById(R.id.rvEntries)
        recyclerView.layoutManager = LinearLayoutManager(this)

        initializeEntries()

        val addButton: Button = findViewById(R.id.btnAddEntry)

        addButton.setOnClickListener {
            val intent = Intent(this, AddEditEntryActivity::class.java)
            addEntryLauncher.launch(intent)
        }
        findViewById<Button>(R.id.btnChangePin).setOnClickListener {
            startActivity(
                Intent(this, PinActivity::class.java).apply {
                    putExtra(PinActivity.EXTRA_CHANGE_PIN, true)
                }
            )
        }
        findViewById<android.widget.Button>(R.id.btnViewMap).setOnClickListener {
            startActivity(
                Intent(this, MapActivity::class.java)
            )
        }
        requestNotificationPermission()
        checkForegroundLocationPermission()
    }

    private fun initializeEntries() {

        repository.addSampleDataIfEmpty(
            onComplete = { samplesAdded ->

                if (samplesAdded) {
                    Toast.makeText(
                        this,
                        "Sample entries added!",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                loadEntries()
            },
            onError = { exception ->
                Toast.makeText(
                    this,
                    "Database error: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun loadEntries() {
        Log.d("GeofenceTrace", "loadEntries() called")
        repository.loadEntries(
            onSuccess = { entries ->
                latestEntries = entries
                entriesLoaded = true

                entryAdapter = EntryAdapter(entries) { entry ->
                    val intent = Intent(this, EntryDetailsActivity::class.java)
                    intent.putExtra(EntryDetailsActivity.EXTRA_ENTRY_ID, entry.id)
                    entryDetailsLauncher.launch(intent)
                }

                recyclerView.adapter = entryAdapter
                Log.d("GeofenceTrace", "Entries loaded: ${entries.size}")
                Log.d("GeofenceTrace", "Starting geofence registration")
                registerEntryGeofences(entries)
            },
            onError = { exception ->
                Toast.makeText(
                    this,
                    "Could not load entries: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
    private fun registerLatestEntriesIfReady() {
        if (entriesLoaded) {
            registerEntryGeofences(latestEntries)
        }
    }

    private fun checkForegroundLocationPermission() {

        val fineGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted) {
            requestBackgroundLocationPermission()
        } else {
            foregroundLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun requestBackgroundLocationPermission() {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            registerLatestEntriesIfReady()
            return
        }

        val backgroundGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (backgroundGranted) {
            registerLatestEntriesIfReady()
            return
        }

        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {

            backgroundLocationLauncher.launch(
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            )

        } else {

            AlertDialog.Builder(this)
                .setTitle("Allow background location")
                .setMessage(
                    "To notify you when you approach a diary entry, " +
                            "the application needs location access even when " +
                            "it is not open.\n\n" +
                            "Please select 'Allow all the time' in the location permission settings."
                )
                .setPositiveButton("Open settings") { _, _ ->

                    waitingForBackgroundPermission = true

                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)
                    )

                    startActivity(intent)
                }
                .setNegativeButton("Not now", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()

        if (waitingForBackgroundPermission) {

            waitingForBackgroundPermission = false

            val granted =
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                registerLatestEntriesIfReady()
            } else {
                Toast.makeText(
                    this,
                    "Background location permission is still disabled.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val granted =
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    private fun registerEntryGeofences(entries: List<Entry>) {
        Log.d("GeofenceTrace", "registerEntryGeofences() called")

        val fineGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val backgroundGranted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted || !backgroundGranted) {
            return
        }

        geofenceHelper.registerGeofences(

            entries = entries,

            onSuccess = {
                Toast.makeText(
                    this,
                    "Geofences registered successfully!",
                    Toast.LENGTH_SHORT
                ).show()
            },

            onError = { exception ->

                Toast.makeText(
                    this,
                    "Could not register geofences: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
}