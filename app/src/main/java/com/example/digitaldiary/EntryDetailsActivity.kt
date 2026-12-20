package com.example.digitaldiary

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.digitaldiary.data.EntryRepository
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