package com.livemachine.academy

import com.livemachine.academy.data.lives.ContestTexts
import com.livemachine.academy.data.lives.LiveAward
import org.junit.Assert.assertEquals
import org.junit.Test

class ContestTextsTest {
    @Test
    fun `textes du concours mensuel`() {
        assertEquals("novembre 2026", ContestTexts.monthLabel("2026-11"))
        assertEquals("1er du concours de novembre 2026", ContestTexts.awardLabel(LiveAward("2026-11", 1)))
        assertEquals("3e", ContestTexts.rank(3))
        assertEquals("1er : 12 mois de Premium · 2e : 6 mois de Premium · 3e : 3 mois de Premium", ContestTexts.prizes(listOf(12, 6, 3)))
        assertEquals("fin dans 2 j 3 h", ContestTexts.remaining(2 * 86_400_000L + 3 * 3_600_000L + 5, 0))
        assertEquals("clôture en cours", ContestTexts.remaining(0, 10))
        assertEquals("1er · 3 likes comptés", ContestTexts.standingLine(1, 3))
        assertEquals("2e · 1 like compté", ContestTexts.standingLine(2, 1))
        assertEquals("Pas encore classé · 0 like compté", ContestTexts.standingLine(1, 0))
    }
}
