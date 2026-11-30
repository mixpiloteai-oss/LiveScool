package com.livemachine.academy

import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.model.myName
import com.livemachine.academy.data.model.ofName
import com.livemachine.academy.data.model.theName
import com.livemachine.academy.data.model.yourName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MachineGrammarTest {
    private fun m(id: String) = MachineCatalog.byId(id)

    @Test
    fun `elision devant une voyelle, logiciel sans article`() {
        val electribe = m("electribe-sampler")
        assertEquals("de l'Electribe Sampler 2", electribe.ofName())
        assertEquals("ton Electribe Sampler 2", electribe.yourName())
        assertEquals("Mon Electribe Sampler 2", electribe.myName(cap = true))
        val ct = m("circuit-tracks")
        assertEquals("la Circuit Tracks", ct.theName())
        assertEquals("de la Circuit Tracks", ct.ofName())
        assertEquals("Ta Circuit Tracks", ct.yourName(cap = true))
        val live = m("ableton-live-12")
        assertEquals("Live 12", live.theName())
        assertEquals("de Live 12", live.ofName())
        assertEquals("ton Live 12", live.yourName())
        assertEquals("Mon Live 12", live.myName(cap = true))
    }

    @Test
    fun `aucune forme fautive pour les 22 entrees du catalogue`() {
        for (p in MachineCatalog.all) {
            for (t in listOf(p.theName(), p.ofName(), p.yourName(), p.myName())) {
                assertFalse(t, Regex("\\b(la|de la|ta|ma) [AEIOUYHaeiouyh]").containsMatchIn(t))
                if (p.category == com.livemachine.academy.data.model.MachineCategory.SOFTWARE) assertFalse(t, Regex("\\b(la|ta|ma) ").containsMatchIn(t))
                assertFalse(t, Regex("\\b(l'|d'|de l')[^AEIOUYHaeiouyh]").containsMatchIn(t))
            }
        }
    }
}
