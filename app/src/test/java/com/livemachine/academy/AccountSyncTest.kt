package com.livemachine.academy

import com.livemachine.academy.data.model.QuizScore
import com.livemachine.academy.data.model.UserProgress
import com.livemachine.academy.domain.account.AccountRules
import com.livemachine.academy.domain.sync.ProgressMerge
import com.livemachine.academy.domain.sync.ProgressSnapshot
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AccountSyncTest {
    @Test
    fun `regles du compte alignees sur le serveur`() {
        assertNull(AccountRules.emailError("tif@mail.com"))
        assertNotNull(AccountRules.emailError("tif@mail"))
        assertNotNull(AccountRules.emailError("pas un mail"))
        assertNull(AccountRules.passwordError("motdepasse1"))
        assertNotNull(AccountRules.passwordError("court1"))
        assertNotNull(AccountRules.passwordError("sanschiffre"))
        assertNotNull(AccountRules.passwordError("12345678"))
        assertNull(AccountRules.codeError("012345"))
        assertNotNull(AccountRules.codeError("12345"))
    }

    private val phoneA = UserProgress(
        completedLessons = setOf("dfam-m1-l1"),
        bestQuizScores = mapOf("dfam-m1-l1" to QuizScore(3, 4)),
        completedChallenges = setOf("dfam-defi-tribe"),
    )
    private val phoneB = UserProgress(
        completedLessons = setOf("dfam-m1-l2"),
        bestQuizScores = mapOf("dfam-m1-l1" to QuizScore(4, 4), "final-dfam-m1" to QuizScore(8, 10)),
        completedSteps = setOf("dfam-m1-l2#0"),
    )

    @Test
    fun `fusion sans perte et meilleur score garde`() {
        val m = ProgressMerge.merge(phoneA, phoneB)
        assertEquals(setOf("dfam-m1-l1", "dfam-m1-l2"), m.completedLessons)
        assertEquals(QuizScore(4, 4), m.bestQuizScores["dfam-m1-l1"])
        assertEquals(QuizScore(8, 10), m.bestQuizScores["final-dfam-m1"])
        assertEquals(setOf("dfam-defi-tribe"), m.completedChallenges)
        assertEquals(m, ProgressMerge.merge(phoneB, phoneA))
        assertEquals(m, ProgressMerge.merge(m, phoneA)) // idempotent
    }

    @Test
    fun `copie JSON aller-retour`() {
        val m = ProgressMerge.merge(phoneA, phoneB)
        val json = Json.encodeToString(ProgressSnapshot.serializer(), ProgressMerge.toSnapshot(m))
        assertEquals(m, ProgressMerge.fromSnapshot(Json.decodeFromString(ProgressSnapshot.serializer(), json)))
        assertEquals(UserProgress(), ProgressMerge.fromSnapshot(ProgressSnapshot(bestQuizScores = mapOf("x" to "abc"))))
    }
}
