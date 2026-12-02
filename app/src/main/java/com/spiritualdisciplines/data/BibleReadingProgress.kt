package com.spiritualdisciplines.data

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Older builds saved comma-separated checkbox positions without plan or start-date metadata.
 * Keep those values intact. New checks belong to a particular plan and start date and name
 * the actual passages, so a changed assignment cannot move a checkmark to another chapter.
 */
internal class BibleReadingProgress private constructor(
    private val legacy: String,
    private val saved: Map<String, Set<String>>
) {
    private val legacyPositions = legacy.split(",").mapNotNull(String::toIntOrNull).toSet()

    fun needsReview(scope: String, previousPassages: List<String>?): Boolean =
        previousPassages != null && legacyPositions.isNotEmpty() && scope !in saved

    fun checked(scope: String, passages: List<String>, previousPassages: List<String>?): Set<String> =
        saved[scope]?.intersect(passages.toSet()) ?: if (saved.isEmpty() && previousPassages == null) {
            passagesAtLegacyPositions(passages)
        } else {
            emptySet()
        }

    fun isComplete(
        scope: String,
        passages: List<String>,
        previousPassages: List<String>?,
        legacyDayMarkedRead: Boolean
    ): Boolean {
        if (passages.isEmpty() || needsReview(scope, previousPassages)) return false
        // Only records without scoped progress can rely on the old date-wide flag.
        if (saved.isEmpty()) return legacyDayMarkedRead
        return checked(scope, passages, previousPassages).containsAll(passages)
    }

    fun passagesAtLegacyPositions(passages: List<String>): Set<String> =
        passages.filterIndexed { index, _ -> index in legacyPositions }.toSet()

    fun carryConfirmed(previousPassages: List<String>, correctedPassages: List<String>): Set<String> =
        passagesAtLegacyPositions(previousPassages).intersect(correctedPassages.toSet())

    fun save(scope: String, checked: Set<String>): String = buildList {
        add(VERSION)
        add(legacy)
        (saved + (scope to checked)).forEach { (key, passages) ->
            add(encode(key) + "|" + passages.joinToString(",", transform = ::encode))
        }
    }.joinToString("\n")

    companion object {
        private const val VERSION = "references-v1"

        fun scope(planId: String, startDateEpoch: Long): String = "$planId:$startDateEpoch"

        fun parse(value: String): BibleReadingProgress {
            val lines = value.split('\n')
            if (lines.firstOrNull() != VERSION) return BibleReadingProgress(value, emptyMap())

            val saved = lines.drop(2).mapNotNull { line ->
                val separator = line.indexOf('|')
                if (separator < 0) return@mapNotNull null
                runCatching {
                    val scope = decode(line.substring(0, separator))
                    val checked = line.substring(separator + 1).split(',')
                        .filter(String::isNotEmpty).map(::decode).toSet()
                    scope to checked
                }.getOrNull()
            }.toMap()
            return BibleReadingProgress(lines.getOrElse(1) { "" }, saved)
        }

        private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")
        private fun decode(value: String) = URLDecoder.decode(value, "UTF-8")
    }
}

/** Exact assignments shipped before the Five Day correction, on days where they differ. */
internal object PreviousFiveDayAssignments {
    private val byDay = mapOf(
        32 to listOf("Exodus 35", "Exodus 36", "Exodus 37", "Philippians 4"),
        85 to listOf("1 Samuel 17", "1 Chronicles 2", "Psalms 39", "Acts 12"),
        100 to listOf("2 Samuel 11", "2 Samuel 12", "1 Chronicles 20", "Psalms 51", "Psalms 31", "Acts 27"),
        129 to listOf("2 Chronicles 5", "2 Chronicles 6", "Psalms 121", "1 Timothy 4"),
        202 to listOf("Jeremiah 37", "Jeremiah 21", "Jeremiah 24", "Psalms 79", "James 5"),
        241 to listOf("Esther 7", "Esther 8", "Esther 9", "Revelation 3"),
        248 to listOf("Job 1", "Job 2", "Job 3", "Psalms 29", "Revelation 9"),
        249 to listOf("Job 4", "Job 5", "Job 6", "Job 7", "Psalms 99", "Revelation 10"),
        250 to listOf("Job 8", "Job 9", "Job 10", "Job 11", "Revelation 11", "Revelation 12"),
    )

    fun passages(planId: String, day: Int): List<String>? {
        if (planId != FiveDayPlan.id || day < 1) return null
        val cycleDay = (day - 1) % FiveDayReadingPlanData.readings.size + 1
        return byDay[cycleDay]
    }
}
