package com.livemachine.academy

import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.content.MachineStyles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MachineStylesTest {
    @Test
    fun `chaque machine a au moins 4 styles detailles sans doublon`() {
        MachineCatalog.all.forEach { m ->
            val g = MachineStyles.of(m)
            assertTrue(m.id, g.size >= 4)
            assertEquals(m.id, g.size, g.map { it.style }.toSet().size)
            g.forEach { assertTrue(m.id, it.role.isNotBlank() && it.howTo.isNotBlank()) }
        }
    }

    /** Les conseils d'une machine avec cours renvoient à des modules qui existent dans son parcours. */
    @Test
    fun `les modules cites existent`() {
        MachineCatalog.all.filter { it.hasCourse }.forEach { m ->
            val titles = m.modules.map { it.title.lowercase() }
            MachineStyles.of(m).forEach { g ->
                assertTrue("${m.id} / ${g.style}", titles.any { g.howTo.lowercase().contains(it) })
            }
        }
    }
}
