package com.example.goalconnect

object FixturesRepository {

    private val matches = mutableListOf(
        Match("19:45", "9 Jan 2021", "Free", "Almaty Arena", "5v5", 6, 10),
        Match("19:45", "11 Jan 2021", "1000₸", "Dostyk", "7v7", 10, 14),
        Match("19:45", "15 Jan 2021", "Free", "Sport Center", "5v5", 3, 10)
    )

    private val joinedIds = mutableSetOf<String>()

    fun getFixtures(): List<FixtureUi> {
        return matches.mapIndexed { index, m ->
            val id = "${m.dateChip}_${m.time}_$index"
            FixtureUi(
                id = id,
                match = m,
                joined = joinedIds.contains(id)
            )
        }
    }

    fun join(id: String) {
        joinedIds.add(id)
    }
}