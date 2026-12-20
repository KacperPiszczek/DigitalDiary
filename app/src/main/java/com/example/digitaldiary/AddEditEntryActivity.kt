package com.example.digitaldiary

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.digitaldiary.data.EntryRepository
import com.example.digitaldiary.model.Entry

class AddEditEntryActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ENTRY_ID = "entry_id"
    }
    private lateinit var repository: EntryRepository

    private lateinit var titleInput: EditText
    private lateinit var textInput: EditText
    private lateinit var saveButton: Button
    private lateinit var cancelButton: Button

    private var entryId: String? = null
    private var existingEntry: Entry? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_editentry)

        repository = EntryRepository()

        titleInput = findViewById(R.id.etEntryTitle)
        textInput = findViewById(R.id.etEntryText)
        saveButton = findViewById(R.id.btnSaveEntry)
        cancelButton = findViewById(R.id.btnCancel)

        cancelButton.setOnClickListener {
            finish()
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
                text = text
            )
        } else {
            Entry(
                title = title,
                text = text,
                createdAt = System.currentTimeMillis()
            )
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