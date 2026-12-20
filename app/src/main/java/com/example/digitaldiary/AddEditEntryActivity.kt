package com.example.digitaldiary

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.digitaldiary.data.EntryRepository
import com.example.digitaldiary.model.Entry
import com.example.digitaldiary.utils.AudioRecorder
import com.example.digitaldiary.utils.LocationHelper

class AddEditEntryActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ENTRY_ID = "entry_id"
    }
    private lateinit var repository: EntryRepository

    private lateinit var titleInput: EditText
    private lateinit var textInput: EditText
    private lateinit var saveButton: Button
    private lateinit var cancelButton: Button

    private lateinit var photoPreview: ImageView

    private var entryId: String? = null
    private var existingEntry: Entry? = null

    private var selectedPhotoData: ByteArray? = null

    private val audioRecorder = AudioRecorder()

    private var isRecording = false
    private var selectedAudioData: ByteArray? = null

    private lateinit var btnRecordAudio: Button
    private lateinit var tvAudioStatus: TextView

    private lateinit var locationHelper: LocationHelper
    private lateinit var tvEntryLocation: TextView
    private lateinit var btnAddLocation: Button

    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null
    private var selectedPlaceName: String? = null

    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val granted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) {
                requestCurrentLocation()
            } else {
                Toast.makeText(
                    this,
                    R.string.location_permission_denied,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private val photoPickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val intent = Intent(this, PhotoEditorActivity::class.java)
                intent.putExtra(
                    PhotoEditorActivity.EXTRA_IMAGE_URI,
                    uri.toString()
                )
                photoEditorLauncher.launch(intent)
            }
        }

    private val photoEditorLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val photoData = result.data?.getByteArrayExtra(
                    PhotoEditorActivity.EXTRA_EDITED_PHOTO
                )

                if (photoData != null) {
                    selectedPhotoData = photoData
                    displayPhoto(photoData)
                }
            }
        }

    private val audioPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                startAudioRecording()
            } else {
                Toast.makeText(
                    this,
                    R.string.microphone_permission_denied,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_editentry)

        repository = EntryRepository()

        titleInput = findViewById(R.id.etEntryTitle)
        textInput = findViewById(R.id.etEntryText)
        saveButton = findViewById(R.id.btnSaveEntry)
        cancelButton = findViewById(R.id.btnCancel)
        photoPreview = findViewById(R.id.ivEntryPhoto)
        btnRecordAudio = findViewById(R.id.btnRecordAudio)
        tvAudioStatus = findViewById(R.id.tvAudioStatus)

        locationHelper = LocationHelper(this)

        tvEntryLocation = findViewById(R.id.tvEntryLocation)
        btnAddLocation = findViewById(R.id.btnAddLocation)

        btnAddLocation.setOnClickListener {
            checkLocationPermissionAndGetLocation()
        }

        btnRecordAudio.setOnClickListener {

            if (isRecording) {
                finishAudioRecording()

            } else {
                val permissionGranted =
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                if (permissionGranted) {
                    startAudioRecording()
                } else {
                    audioPermissionLauncher.launch(
                        Manifest.permission.RECORD_AUDIO
                    )
                }
            }
        }

        cancelButton.setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btnAddPhoto).setOnClickListener {
            photoPickerLauncher.launch("image/*")
        }

        saveButton.setOnClickListener {
            saveEntry()
        }
        entryId = intent.getStringExtra(EXTRA_ENTRY_ID)

        if (entryId != null) {
            findViewById<TextView>(R.id.tvScreenTitle).text =
                getString(R.string.edit_entry)

            loadExistingEntry()
        }
    }

    private fun checkLocationPermissionAndGetLocation() {

        val hasFinePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val hasCoarsePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (hasFinePermission || hasCoarsePermission) {
            requestCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun requestCurrentLocation() {

        btnAddLocation.isEnabled = false
        btnAddLocation.text = getString(R.string.getting_location)

        locationHelper.getCurrentLocation(

            onSuccess = { result ->

                selectedLatitude = result.latitude
                selectedLongitude = result.longitude
                selectedPlaceName = result.placeName

                updateLocationDisplay()

                btnAddLocation.isEnabled = true
                btnAddLocation.text = getString(R.string.change_location)
            },

            onError = { message ->

                Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_LONG
                ).show()

                btnAddLocation.isEnabled = true
                btnAddLocation.text = getString(R.string.add_location)
            }
        )
    }

    private fun updateLocationDisplay() {

        tvEntryLocation.text = when {
            selectedPlaceName != null -> selectedPlaceName

            selectedLatitude != null && selectedLongitude != null -> {
                getString(
                    R.string.location_coordinates,
                    selectedLatitude,
                    selectedLongitude
                )
            }

            else -> getString(R.string.location_not_set)
        }
    }

    private fun startAudioRecording() {
        try {
            audioRecorder.startRecording(this) {

                runOnUiThread {
                    finishAudioRecording()
                }
            }

            isRecording = true

            btnRecordAudio.setText(R.string.stop_recording)
            tvAudioStatus.setText(R.string.recording_in_progress)

        } catch (e: Exception) {
            audioRecorder.release()

            Toast.makeText(
                this,
                R.string.recording_failed,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun finishAudioRecording() {

        val audioBytes = audioRecorder.stopRecording()

        isRecording = false
        btnRecordAudio.setText(R.string.start_recording)

        if (audioBytes == null || audioBytes.isEmpty()) {
            Toast.makeText(
                this,
                R.string.recording_failed,
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        selectedAudioData = audioBytes

        tvAudioStatus.setText(R.string.recording_saved)
    }

    override fun onDestroy() {
        audioRecorder.release()
        super.onDestroy()
    }

    private fun displayPhoto(photoData: ByteArray) {
        val bitmap = BitmapFactory.decodeByteArray(
            photoData,
            0,
            photoData.size
        )

        if (bitmap != null) {
            photoPreview.setImageBitmap(bitmap)
            photoPreview.visibility = View.VISIBLE
        }
    }

    private fun loadExistingEntry() {
        saveButton.isEnabled = false

        repository.getEntry(
            entryId = entryId!!,
            onSuccess = { entry ->
                if (entry == null) {
                    Toast.makeText(
                        this,
                        R.string.entry_not_found,
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                    return@getEntry
                }

                existingEntry = entry
                titleInput.setText(entry.title)
                textInput.setText(entry.text)

                selectedLatitude = entry.latitude
                selectedLongitude = entry.longitude
                selectedPlaceName = entry.placeName

                updateLocationDisplay()

                entry.photoData?.let { photoData ->
                    selectedPhotoData = photoData
                    displayPhoto(photoData)
                }
                selectedAudioData = entry.audioData

                tvAudioStatus.text = if (selectedAudioData != null) {
                    getString(R.string.recording_saved)
                } else {
                    ""
                }

                saveButton.isEnabled = true
            },
            onError = { exception ->
                Toast.makeText(
                    this,
                    getString(R.string.load_entry_failed, exception.message ?: ""),
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        )
    }

    private fun saveEntry() {
        val title = titleInput.text.toString().trim()
        val text = textInput.text.toString().trim()

        if (title.isEmpty()) {
            titleInput.error = getString(R.string.entry_title_required)
            return
        }

        if (text.isEmpty()) {
            textInput.error = getString(R.string.entry_text_required)
            return
        }

        val entry = if (existingEntry != null) {
            existingEntry!!.copy(
                title = title,
                text = text,
                photoData = selectedPhotoData,
                audioData = selectedAudioData,
                latitude = selectedLatitude,
                longitude = selectedLongitude,
                placeName = selectedPlaceName
            )
        } else {
            Entry(
                title = title,
                text = text,
                createdAt = System.currentTimeMillis(),
                photoData = selectedPhotoData,
                audioData = selectedAudioData,
                latitude = selectedLatitude,
                longitude = selectedLongitude,
                placeName = selectedPlaceName
            )
        }

        val totalMediaSize =
            (selectedPhotoData?.size ?: 0) +
                    (selectedAudioData?.size ?: 0)

        if (totalMediaSize > 850 * 1024) {
            Toast.makeText(
                this,
                R.string.media_too_large,
                Toast.LENGTH_LONG
            ).show()

            return
        }

        saveButton.isEnabled = false

        if (existingEntry != null) {
            repository.updateEntry(
                entry = entry,
                onSuccess = { finishSuccessfully() },
                onError = { exception -> handleSaveError(exception) }
            )
        } else {
            repository.addEntry(
                entry = entry,
                onSuccess = { finishSuccessfully() },
                onError = { exception -> handleSaveError(exception) }
            )
        }
    }
    private fun finishSuccessfully() {
        Toast.makeText(
            this,
            R.string.entry_saved,
            Toast.LENGTH_SHORT
        ).show()

        setResult(RESULT_OK)
        finish()
    }

    private fun handleSaveError(exception: Exception) {
        saveButton.isEnabled = true

        Toast.makeText(
            this,
            getString(R.string.save_failed, exception.message ?: ""),
            Toast.LENGTH_LONG
        ).show()
    }
}