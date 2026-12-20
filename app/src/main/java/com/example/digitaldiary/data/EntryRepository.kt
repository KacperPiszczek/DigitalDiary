
package com.example.digitaldiary.data

import com.example.digitaldiary.model.Entry
import com.example.digitaldiary.model.SampleData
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
                    batch.set(document, entry)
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

                val entries = documents.mapNotNull { document ->
                    document.toObject(Entry::class.java)
                        .copy(id = document.id)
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
            .set(newEntry)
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
                    val entry = document.toObject(Entry::class.java)
                        ?.copy(id = document.id)
                    onSuccess(entry)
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
            .set(entry)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }
}
