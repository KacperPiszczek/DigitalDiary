package com.example.digitaldiary

import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.digitaldiary.data.EntryRepository
import com.example.digitaldiary.model.Entry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EntryDetailsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ENTRY_ID = "entry_id"
    }

    private lateinit var repository: EntryRepository
    private var entryId: String = ""

    private lateinit var titleView: TextView
    private lateinit var dateView: TextView
    private lateinit var locationView: TextView
    private lateinit var textView: TextView

    private var mediaPlayer: MediaPlayer? = null
    private var audioFile: File? = null
    private lateinit var btnPlayAudio: Button

    private var currentEntry: Entry? = null

    private val editEntryLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadEntry()
                setResult(RESULT_OK)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_entry_details)

        repository = EntryRepository()

        entryId = intent.getStringExtra(EXTRA_ENTRY_ID) ?: ""

        titleView = findViewById(R.id.tvDetailsTitle)
        dateView = findViewById(R.id.tvDetailsDate)
        locationView = findViewById(R.id.tvDetailsLocation)
        textView = findViewById(R.id.tvDetailsText)
        btnPlayAudio = findViewById(R.id.btnPlayAudio)

        btnPlayAudio.setOnClickListener {
            if (mediaPlayer?.isPlaying == true) {
                stopAudioPlayback()
            } else {
                playAudio()
            }
        }

        if (entryId.isEmpty()) {
            finish()
            return
        }

        findViewById<Button>(R.id.btnEditEntry).setOnClickListener {
            val intent = Intent(this, AddEditEntryActivity::class.java)
            intent.putExtra(AddEditEntryActivity.EXTRA_ENTRY_ID, entryId)
            editEntryLauncher.launch(intent)
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }

        loadEntry()

    }
    private fun playAudio() {
        val entry = currentEntry ?: return
        val audioBytes = entry.audioData

        if (audioBytes == null || audioBytes.isEmpty()) {
            Toast.makeText(this, R.string.no_audio_available, Toast.LENGTH_SHORT).show()
            return
        }

        try {
            stopAudioPlayback()

            val file = File(cacheDir, "entry_recording.m4a")
            file.writeBytes(audioBytes)
            audioFile = file

            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)

                setOnCompletionListener {
                    stopAudioPlayback()
                }

                prepare()
                start()
            }

            btnPlayAudio.setText(R.string.stop_playback)

        } catch (e: Exception) {
            stopAudioPlayback()
            Toast.makeText(this, R.string.audio_playback_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopAudioPlayback() {
        mediaPlayer?.let {
            try {
                if (it.isPlaying) {
                    it.stop()
                }
            } catch (_: IllegalStateException) {
            }

            it.release()
        }

        mediaPlayer = null
        audioFile?.delete()
        audioFile = null

        btnPlayAudio.setText(R.string.play_recording)
    }
    override fun onDestroy() {
        stopAudioPlayback()
        super.onDestroy()
    }

    private fun loadEntry() {
        repository.getEntry(
            entryId = entryId,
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
                currentEntry = entry
                btnPlayAudio.visibility =
                    if (entry.audioData != null) View.VISIBLE else View.GONE

                titleView.text = entry.title
                textView.text = entry.text

                val formatter = SimpleDateFormat(
                    "dd.MM.yyyy HH:mm",
                    Locale.getDefault()
                )
                dateView.text = formatter.format(Date(entry.createdAt))

                if (!entry.placeName.isNullOrBlank()) {
                    locationView.visibility = View.VISIBLE
                    locationView.text = entry.placeName
                } else {
                    locationView.visibility = View.GONE
                }

                val photoView: ImageView = findViewById(R.id.ivDetailsPhoto)

                if (entry.photoData != null) {
                    val bitmap = BitmapFactory.decodeByteArray(
                        entry.photoData,
                        0,
                        entry.photoData!!.size
                    )

                    if (bitmap != null) {
                        photoView.setImageBitmap(bitmap)
                        photoView.visibility = View.VISIBLE
                    }
                } else {
                    photoView.visibility = View.GONE
                }

            },
            onError = { exception ->
                Toast.makeText(
                    this,
                    getString(R.string.load_entry_failed, exception.message ?: ""),
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
}