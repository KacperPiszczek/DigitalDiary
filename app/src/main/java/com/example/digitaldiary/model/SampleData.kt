package com.example.digitaldiary.model

object SampleData {

    fun getEntries(): List<Entry> {

        val currentTime = System.currentTimeMillis()
        val oneDay = 24 * 60 * 60 * 1000L

        return listOf(

            Entry(
                id = "sample001",
                title = "Trip to Warsaw",
                text = "Visited the old town today. " +
                        "The architecture was beautiful " +
                        "and I took a long walk around the city.",
                createdAt = currentTime - oneDay,
                latitude = 52.2297,
                longitude = 21.0122,
                placeName = "Warsaw, Poland"
            ),

            Entry(
                id = "sample002",
                title = "A quiet afternoon",
                text = "Spent the afternoon reading a book " +
                        "and drinking coffee. A nice break " +
                        "from studying.",
                createdAt = currentTime - 2 * oneDay,
                latitude = 52.4064,
                longitude = 16.9252,
                placeName = "Poznan, Poland"
            ),

            Entry(
                id = "sample003",
                title = "Programming project",
                text = "Finally made progress on my " +
                        "Android application. The basic " +
                        "structure is coming together.",
                createdAt = currentTime - 3 * oneDay,
                latitude = null,
                longitude = null,
                placeName = null
            ),

            Entry(
                id = "sample004",
                title = "Weekend walk",
                text = "Went for a walk in the park. " +
                        "The weather was excellent.",
                createdAt = currentTime - 5 * oneDay,
                latitude = 52.2298,
                longitude = 21.0067,
                placeName = "Lazienki Park, Warsaw"
            ),

            Entry(
                id = "sample005",
                title = "A memorable day",
                text = "Had a great day exploring a new " +
                        "place. I should definitely come " +
                        "back here sometime.",
                createdAt = currentTime - 7 * oneDay,
                latitude = 50.0647,
                longitude = 19.9450,
                placeName = "Krakow, Poland"
            )
        )
    }
}