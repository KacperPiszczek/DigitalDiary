package com.example.digitaldiary

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.digitaldiary.adapters.EntryAdapter
import com.example.digitaldiary.data.EntryRepository

class MainActivity : AppCompatActivity() {

    private lateinit var repository: EntryRepository
    private lateinit var recyclerView: RecyclerView
    private lateinit var entryAdapter: EntryAdapter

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

                entryAdapter = EntryAdapter(entries)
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