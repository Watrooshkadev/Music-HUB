package com.watrooshkadev.musichub

import com.watrooshkadev.musichub.integrations.youtube.YouTubeTrack

private val annotations = Regex("""\([^)]*\)|\[[^]]*]""")
private val foreignCyrillic = Regex("[іїєґўәғқңөұүһҷӯӣђљњћџј]")
private val spanish = Regex("""[ñ¿¡]|\b(el|los|las|una|del|que|por|para|con|sin|eres|mi|te|yo|tu|amor|vida|corazón|noche)\b""")

// Search returns titles and uploaders, not the language of the vocals.
internal fun YouTubeTrack.matchesLanguage(language: String): Boolean {
    if (language.isBlank()) return true
    val name = title.substringAfterLast(" - ").replace(annotations, " ").lowercase().trim()
    val letters = name.filter { it.isLetter() }
    val latin = letters.count { it in 'a'..'z' || it in "áéíóúüñ" }
    return when (language) {
        "Русский" -> !foreignCyrillic.containsMatchIn(name) &&
            letters.count { it in 'а'..'я' || it == 'ё' } > letters.length / 2
        "Корейский" -> letters.any { it in '가'..'힣' }
        "Испанский" -> latin > letters.length / 2 && spanish.containsMatchIn(name)
        "Английский" -> latin > letters.length / 2 && !spanish.containsMatchIn(name)
        else -> true
    }
}

internal fun YouTubeTrack.flowKey() = HubSong(this, "").signature()?.replace('ё', 'е') ?: "id:$id"

internal fun List<YouTubeTrack>.withoutRecent(recent: List<YouTubeTrack>): List<YouTubeTrack> {
    val ids = recent.mapTo(mutableSetOf()) { it.id }
    val songs = recent.mapTo(mutableSetOf()) { it.flowKey() }
    return filter { ids.add(it.id) && songs.add(it.flowKey()) }
}

internal const val FLOW_GAP = 30

internal fun FlowOptions.searchTerms(term: String?): List<String> {
    if (term.isNullOrBlank()) return emptyList()
    val styles = genres.shuffled().ifEmpty { listOf("") }
    val year = java.time.Year.now().value - kotlin.random.Random.nextInt(0, 10)
    val topics = when (mode) {
        FlowMode.ENERGY -> listOf("танцевальные хиты", "энергичные песни", "музыка для тренировок")
        FlowMode.CALM -> listOf("спокойные песни", "для отдыха", "тихие песни")
        else -> listOf("новинки", "хиты", "открытия", "лучшие песни", "новые имена", "премьеры", "популярные песни", "хиты $year", "лучшие песни $year")
    }.shuffled()
    return buildList {
        add(query(term, styles.first()))
        for ((i, topic) in topics.withIndex()) {
            val style = styles[(i + 1) % styles.size]
            val base = if (seed != null) "$term $topic" else topic
            add(query(base, style))
        }
    }.distinct()
}
