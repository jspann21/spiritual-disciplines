package com.spiritualdisciplines.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BibleReadingProgressTest {
    private val plan = "fiveday"
    private val scope = BibleReadingProgress.scope(plan, 20_454L)

    @Test
    fun insertedPsalmDoesNotInheritThePhilippiansCheck() {
        val previous = requireNotNull(PreviousFiveDayAssignments.passages(plan, 32))
        val current = FiveDayReadingPlanData.readings[31].passages
        val legacy = BibleReadingProgress.parse("0,1,2,3")

        assertTrue(legacy.needsReview(scope, previous))
        assertTrue(legacy.checked(scope, current, previous).isEmpty())
        val carried = legacy.carryConfirmed(previous, current)
        assertEquals(setOf("Exodus 35", "Exodus 36", "Exodus 37", "Philippians 4"), carried)

        val saved = BibleReadingProgress.parse(legacy.save(scope, carried))
        assertFalse(saved.needsReview(scope, previous))
        assertEquals(carried, saved.checked(scope, current, previous))
        assertFalse(saved.checked(scope, current, previous).contains("Psalms 26"))
    }

    @Test
    fun checkedDuplicateRevelationDoesNotBecomeAChapterNeverRead() {
        val previous = requireNotNull(PreviousFiveDayAssignments.passages(plan, 248))
        val current = FiveDayReadingPlanData.readings[247].passages
        val legacy = BibleReadingProgress.parse("4")

        assertEquals(setOf("Revelation 9"), legacy.passagesAtLegacyPositions(previous))
        assertTrue(legacy.needsReview(scope, previous))
        assertTrue(legacy.carryConfirmed(previous, current).isEmpty())
        assertEquals("Revelation 10", current.last())
    }

    @Test
    fun emptyDecisionKeepsLegacyForOtherContextsAndIsNotPromptedAgain() {
        val previous = requireNotNull(PreviousFiveDayAssignments.passages(plan, 32))
        val current = FiveDayReadingPlanData.readings[31].passages
        val otherPlan = BibleReadingProgress.scope("mcheyne", 20_454L)
        val changedStart = BibleReadingProgress.scope(plan, 20_455L)
        val otherReferences = setOf("Psalms 9:1–3, 6 | John 1")
        val first = BibleReadingProgress.parse("1,3")
        val fromOtherPlan = BibleReadingProgress.parse(first.save(otherPlan, otherReferences))
        val resolved = BibleReadingProgress.parse(fromOtherPlan.save(scope, emptySet()))

        assertFalse(resolved.needsReview(scope, previous))
        assertTrue(resolved.checked(scope, current, previous).isEmpty())
        assertEquals(otherReferences, resolved.checked(otherPlan, otherReferences.toList(), null))
        assertTrue(resolved.needsReview(changedStart, previous))
        assertEquals(setOf("Exodus 36", "Philippians 4"), resolved.passagesAtLegacyPositions(previous))
    }

    @Test
    fun unchangedAssignmentsStillShowExistingChecksAndNewUsersHaveNothingToReview() {
        val unchanged = listOf("Exodus 32", "Exodus 33", "Exodus 34", "Philippians 3")
        val legacy = BibleReadingProgress.parse("0,3")
        val newUser = BibleReadingProgress.parse("")
        assertNull(PreviousFiveDayAssignments.passages(plan, 31))
        assertNull(PreviousFiveDayAssignments.passages("mcheyne", 32))
        assertEquals(setOf("Exodus 32", "Philippians 3"), legacy.checked(scope, unchanged, null))
        val prior = PreviousFiveDayAssignments.passages(plan, 32)
        assertNotNull(prior)
        assertEquals(prior, PreviousFiveDayAssignments.passages(plan, 292))
        assertFalse(newUser.needsReview(scope, prior))
    }

    @Test
    fun catchUpDoesNotBorrowCompletionFromAnotherPlanOrStartDate() {
        val otherScope = BibleReadingProgress.scope("mcheyne", 20_454L)
        val shiftedScope = BibleReadingProgress.scope(plan, 20_455L)
        val first = listOf("Genesis 1", "Psalms 19")
        val other = listOf("Matthew 1", "Ezra 1")
        val completeFirst = BibleReadingProgress.parse(
            BibleReadingProgress.parse("").save(scope, first.toSet())
        )

        assertTrue(completeFirst.isComplete(scope, first, null, true))
        assertFalse(completeFirst.isComplete(otherScope, other, null, true))
        assertFalse(completeFirst.isComplete(shiftedScope, first, null, true))

        val partialOther = BibleReadingProgress.parse(completeFirst.save(otherScope, setOf(other.first())))
        assertFalse(partialOther.isComplete(otherScope, other, null, false))
        assertTrue(partialOther.isComplete(scope, first, null, false))
        assertEquals(first.toSet(), partialOther.checked(scope, first, null))
    }

    @Test
    fun catchUpPreservesLegacyCompletionUnlessAnAffectedDayNeedsReview() {
        val legacy = BibleReadingProgress.parse("0,1,2,3")
        val corrected = FiveDayReadingPlanData.readings[31].passages
        val previous = requireNotNull(PreviousFiveDayAssignments.passages(plan, 32))
        val carried = legacy.carryConfirmed(previous, corrected)
        assertTrue(legacy.isComplete(scope, previous, null, true))
        assertFalse(legacy.isComplete(scope, corrected, previous, true))
        val resolved = BibleReadingProgress.parse(legacy.save(scope, carried))
        assertFalse(resolved.isComplete(scope, corrected, previous, true))
        val finished = BibleReadingProgress.parse(resolved.save(scope, corrected.toSet()))
        assertTrue(finished.isComplete(scope, corrected, previous, false))
    }

    @Test
    fun fiveDayPlanContainsEveryChapterOnce() {
        val assignments = FiveDayReadingPlanData.readings
        assertEquals((1..260).toList(), assignments.map { it.dayOfYear })
        val passages = assignments.flatMap { it.passages }
        assertEquals(1_189, passages.size)
        assertEquals(1_189, passages.toSet().size)
        assertTrue(passages.containsAll(listOf("Psalms 26", "Psalms 32", "2 Chronicles 7", "Jeremiah 34", "Esther 10")))
    }
}
