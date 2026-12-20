
package com.example.digitaldiary.data

import com.example.digitaldiary.model.Entry
import com.example.digitaldiary.model.SampleData
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore

class EntryRepository {

    private val db = FirebaseFirestore.getInstance()
    private val entriesCollection = db.collection("entries")

    fun addSampleDataIfEmpty(
        onComplete: (Boolean) -> Unit,
        onError: (Exception) -> Unit
    ) {
        entriesCollection.get()
            .addOnSuccessListener { documents ->

                if (!documents.isEmpty) {
                    onComplete(false)
                    return@addOnSuccessListener
                }

                val sampleEntries = SampleData.getEntries()
                val batch = db.batch()

                for (entry in sampleEntries) {
                    val document = entriesCollection.document(entry.id)
                    batch.set(document, entry.toFirestoreMap())
                }

                batch.commit()
                    .addOnSuccessListener {
                        onComplete(true)
                    }
                    .addOnFailureListener { exception ->
                        onError(exception)
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    fun loadEntries(
        onSuccess: (List<Entry>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        entriesCollection
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->

                val entries = documents.map { document ->
                    documentToEntry(document)
                }

                onSuccess(entries)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    fun addEntry(
        entry: Entry,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val entryId = java.util.UUID.randomUUID().toString()
        val newEntry = entry.copy(id = entryId)

        entriesCollection.document(entryId)
            .set(newEntry.toFirestoreMap())
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    fun getEntry(
        entryId: String,
        onSuccess: (Entry?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        entriesCollection.document(entryId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    onSuccess(documentToEntry(document))
                } else {
                    onSuccess(null)
                }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    fun updateEntry(
        entry: Entry,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        entriesCollection.document(entry.id)
            .set(entry.toFirestoreMap())
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    private fun Entry.toFirestoreMap(): Map<String, Any?> {
        return hashMapOf(
            "id" to id,
            "title" to title,
            "text" to text,
            "createdAt" to createdAt,
            "latitude" to latitude,
            "longitude" to longitude,
            "placeName" to placeName,
            "photoData" to photoData?.let { Blob.fromBytes(it) },
            "audioData" to audioData?.let { Blob.fromBytes(it) }
        )
    }

    private fun documentToEntry(
        document: com.google.firebase.firestore.DocumentSnapshot
    ): Entry {
        return Entry(
            id = document.id,
            title = document.getString("title") ?: "",
            text = document.getString("text") ?: "",
            createdAt = document.getLong("createdAt") ?: 0L,
            latitude = document.getDouble("latitude"),
            longitude = document.getDouble("longitude"),
            placeName = document.getString("placeName"),
            photoData = document.getBlob("photoData")?.toBytes(),
            audioData = document.getBlob("audioData")?.toBytes()
        )
    }
}
