package com.livemachine.academy

import com.livemachine.academy.data.content.DerivedExtras
import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.model.MusicStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Commandes photo et défis dérivés du contenu vérifié de chaque cours. */
class DerivedExtrasTest {
    private val withCourse = MachineCatalog.all.filter { it.hasCourse }

    @Test
    fun `chaque machine avec cours a des commandes photo citant le manuel`() {
        withCourse.forEach { m ->
            assertTrue(m.id, m.identifiableControls.size >= 4)
            assertEquals(m.id, m.identifiableControls.size, m.identifiableControls.map { it.id }.toSet().size)
        }
    }

    @Test
    fun `chaque machine avec cours a des defis routes vers sa progression`() {
        val ids = mutableSetOf<String>()
        withCourse.forEach { m ->
            assertTrue(m.id, m.challenges.isNotEmpty())
            val moduleIds = m.modules.map { it.id }.toSet()
            val lessonIds = m.lessons.map { it.id }.toSet()
            m.challenges.forEach { c ->
                assertTrue(c.id, ids.add(c.id))
                assertTrue(c.id, c.id !in lessonIds)
                assertTrue(c.id, c.requiredModuleId in moduleIds)
                assertTrue(c.id, c.steps.isNotEmpty() && c.manualRefs.isNotEmpty())
                assertEquals(c.id, m.id, MachineCatalog.machineOfProgressId(c.id))
            }
        }
    }

    @Test
    fun `un defi par style pour chaque cours recent`() {
        withCourse.filter { it.id != MachineCatalog.ELECTRIBE_ID && it.id != MachineCatalog.CIRCUIT_TRACKS_ID }.forEach { m ->
            assertEquals(m.id, MusicStyle.entries.toList(), m.challenges.map { it.style })
            m.challenges.forEach { c ->
                assertTrue(c.id, c.steps.count { it.startsWith("Partie ") } >= 2)
                assertTrue(c.id, c.manualRefs.size >= 2)
            }
        }
    }

    @Test
    fun `style detecte d'apres le premier style nomme`() {
        assertEquals(MusicStyle.HARDTEK, DerivedExtras.styleOf("Hardtek / tribe : kick"))
        assertEquals(MusicStyle.TRIBE, DerivedExtras.styleOf("TribeCore"))
        assertEquals(MusicStyle.ACIDCORE, DerivedExtras.styleOf("Acidcore : résonance"))
        assertEquals(MusicStyle.MENTALCORE, DerivedExtras.styleOf("Mentalcore / acidcore : gammes"))
        assertNull(DerivedExtras.styleOf("Free party : resampling"))
        assertNull(DerivedExtras.styleOf(null))
    }
}
