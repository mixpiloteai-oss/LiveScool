package com.livemachine.academy

import com.livemachine.academy.domain.forum.ForumRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForumRulesTest {
    @Test
    fun `pseudo, titre et message valides selon les limites du serveur`() {
        assertNull(ForumRules.pseudoError("Tif_42"))
        assertNull(ForumRules.pseudoError("Zoé B."))
        assertNotNull(ForumRules.pseudoError("x"))
        assertNotNull(ForumRules.pseudoError("<script>"))
        assertNotNull(ForumRules.pseudoError("a".repeat(25)))
        assertNull(ForumRules.titleError("Kick tribe"))
        assertNotNull(ForumRules.titleError("ok"))
        assertNull(ForumRules.bodyError("Comment régler le pitch ?"))
        assertNotNull(ForumRules.bodyError("voir https://exemple.com"))
        assertNotNull(ForumRules.bodyError("a".repeat(2001)))
    }

    @Test
    fun `dates relatives`() {
        val now = 10_000_000_000L
        assertEquals("à l'instant", ForumRules.ago(now - 5_000, now))
        assertEquals("il y a 5 min", ForumRules.ago(now - 5 * 60_000, now))
        assertEquals("il y a 3 h", ForumRules.ago(now - 3 * 3_600_000, now))
        assertEquals("il y a 2 j", ForumRules.ago(now - 2 * 86_400_000L, now))
        assertEquals("il y a 2 sem.", ForumRules.ago(now - 14 * 86_400_000L, now))
        assertEquals("à l'instant", ForumRules.ago(now + 60_000, now))
    }

    @Test
    fun `charte complete`() {
        assertTrue(ForumRules.CHARTER.size >= 5)
        assertTrue(ForumRules.CHARTER.any { it.contains("publics") })
        assertTrue(ForumRules.CHARTER.any { it.contains("signalé") })
    }
}
