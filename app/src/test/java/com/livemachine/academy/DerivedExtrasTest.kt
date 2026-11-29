package com.livemachine.academy

import com.livemachine.academy.data.content.DerivedExtras
import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.content.MachineStyles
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
        withCourse.filter { it.category != com.livemachine.academy.data.model.MachineCategory.SOFTWARE }.forEach { m ->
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
    fun `un defi pour chaque style de chaque machine avec cours`() {
        val core = listOf(MusicStyle.HARDTEK, MusicStyle.TRIBE, MusicStyle.ACIDCORE, MusicStyle.MENTALCORE)
        withCourse.forEach { m ->
            val styles = m.challenges.map { it.style }.toSet()
            core.forEach { assertTrue("${m.id} sans défi $it", it in styles) }
            MachineStyles.of(m).forEach { g ->
                val s = MusicStyle.fromName(g.style)
                assertTrue("${m.id} : style inconnu ${g.style}", s != null)
                assertTrue("${m.id} sans défi ${g.style}", s in styles)
            }
            m.challenges.filter { it.id.contains("defi-") }.forEach { c ->
                assertTrue(c.id, c.steps.count { it.startsWith("Partie ") } >= 2)
                assertTrue(c.id, c.manualRefs.isNotEmpty())
                assertTrue(c.id, c.title.contains(m.name))
                assertTrue(c.id, c.steps.any { it.contains("Commandes :") && it.contains(" p. ") })
                assertTrue(c.id, c.steps.any { it.contains("Réglage :") })
                assertTrue(c.id, c.steps.any { it.contains("À faire :") })
            }
        }
    }

    /** Chaque défi est unique : dans une machine, deux styles ne reprennent jamais les mêmes leçons ; titres uniques partout. */
    @Test
    fun `defis uniques et personnalises par machine`() {
        val titles = mutableSetOf<String>()
        withCourse.forEach { m ->
            val derived = m.challenges.filter { it.id.contains("defi-") }
            val combos = derived.map { c -> c.steps.filter { it.startsWith("Partie ") }.map { it.substringAfter("leçon ") }.toSet() }
            assertEquals("${m.id} : deux défis ont les mêmes leçons", combos.size, combos.toSet().size)
            derived.forEach { c ->
                assertTrue(c.id, titles.add(c.title))
                assertTrue(c.id, c.goal.contains(m.name) && c.goal.contains("Contrainte"))
                assertTrue(c.id, c.steps.first().startsWith("Structure du morceau"))
            }
        }
    }

    @Test
    fun `styles cites sans confusion`() {
        assertTrue(MusicStyle.TRIBE.citedIn("Tribe : percussions"))
        assertTrue(!MusicStyle.TRIBE.citedIn("Tribecore : roulements"))
        assertTrue(MusicStyle.TRIBECORE.citedIn("TribeCore"))
        assertTrue(!MusicStyle.ACIDCORE.citedIn("Acid techno"))
        assertTrue(MusicStyle.ACID_TECHNO.citedIn("Acid techno"))
        assertTrue(!MusicStyle.TECHNO.citedIn("Acid techno"))
        assertEquals(MusicStyle.FREE_PARTY, MusicStyle.fromName("Free party (live hybride)"))
        assertEquals(MusicStyle.HIPHOP_LOFI, MusicStyle.fromName("Hip-hop / lo-fi"))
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
