package com.example.digitaldiary.model

data class Entry(
        var id: String = "",
        var title: String = "",
        var text: String = "",
        var createdAt: Long = 0L,
        var latitude: Double? = null,
        var longitude: Double? = null,
        var placeName: String? = null,
        var photoData: ByteArray? = null,
        var audioData: ByteArray? = null
)