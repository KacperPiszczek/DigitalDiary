package com.example.digitaldiary

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.digitaldiary.data.EntryRepository
import com.example.digitaldiary.model.Entry
import org.json.JSONArray
import org.json.JSONObject

class MapActivity : AppCompatActivity() {

    private lateinit var repository: EntryRepository
    private lateinit var mapWebView: WebView

    private var mapPageLoaded = false
    private var pendingEntries: List<Entry>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_map)

        repository = EntryRepository()

        mapWebView = findViewById(R.id.mapWebView)

        mapWebView.settings.javaScriptEnabled = true

        mapWebView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)

                mapPageLoaded = true

                pendingEntries?.let { entries ->
                    displayEntriesOnMap(entries)
                }
            }
        }

        mapWebView.loadUrl("file:///android_asset/diary_map.html")

        loadEntries()
    }

    private fun loadEntries() {

        repository.loadEntries(

            onSuccess = { entries ->

                pendingEntries = entries.filter { entry ->
                    entry.latitude != null &&
                            entry.longitude != null
                }

                if (mapPageLoaded) {
                    displayEntriesOnMap(pendingEntries!!)
                }
            },

            onError = { error ->

                Toast.makeText(
                    this,
                    "Could not load diary entries: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun displayEntriesOnMap(entries: List<Entry>) {

        val jsonArray = JSONArray()

        entries.forEach { entry ->

            val jsonEntry = JSONObject().apply {
                put("title", entry.title)
                put("placeName", entry.placeName ?: "")
                put("latitude", entry.latitude)
                put("longitude", entry.longitude)
            }

            jsonArray.put(jsonEntry)
        }

        mapWebView.evaluateJavascript(
            "displayEntries($jsonArray);",
            null
        )
    }

    override fun onDestroy() {
        mapWebView.destroy()
        super.onDestroy()
    }
}
