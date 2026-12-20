package com.example.digitaldiary

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.digitaldiary.adapters.EntryAdapter
import com.example.digitaldiary.data.EntryRepository

class MainActivity : AppCompatActivity() {

    private val entryDetailsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadEntries()
            }
        }
    private lateinit var repository: EntryRepository
    private lateinit var recyclerView: RecyclerView
    private lateinit var entryAdapter: EntryAdapter

    private val addEntryLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadEntries()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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

        recyclerView = findViewById(R.id.rvEntries)
        recyclerView.layoutManager = LinearLayoutManager(this)

        initializeEntries()

        val addButton: Button = findViewById(R.id.btnAddEntry)

        addButton.setOnClickListener {
            val intent = Intent(this, AddEditEntryActivity::class.java)
            addEntryLauncher.launch(intent)
        }
        findViewById<android.widget.Button>(R.id.btnViewMap).setOnClickListener {
            startActivity(
                Intent(this, MapActivity::class.java)
            )
        }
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
        repository.loadEntries(
            onSuccess = { entries ->
                entryAdapter = EntryAdapter(entries) { entry ->
                    val intent = Intent(this, EntryDetailsActivity::class.java)
                    intent.putExtra(EntryDetailsActivity.EXTRA_ENTRY_ID, entry.id)
                    entryDetailsLauncher.launch(intent)
                }

                recyclerView.adapter = entryAdapter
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
}