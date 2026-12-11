package tv.own.owntv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.content.StreamingWorlds
import tv.own.owntv.core.model.ChannelEntity

class StreamingWorldsTest {

    @Test
    fun normalizeCategoryUnifiesSeparators() {
        assertEquals("DE · Filme", StreamingWorlds.normalizeCategory("DE | Filme"))
        assertEquals("Filme", StreamingWorlds.normalizeCategory("  Filme  "))
        assertEquals("Sport & Diagnose", StreamingWorlds.normalizeCategory("Sport & Diagnose"))
    }

    @Test
    fun sortedCategoriesGermanFirst() {
        val sorted = StreamingWorlds.sortedCategories(listOf("Polnische Filme", "Deutsche Filme", "99 Clips"))
        assertEquals("Deutsche Filme", sorted.first())
    }

    @Test
    fun detectLanguageAndAdult() {
        val german = ChannelEntity(providerId = 1, name = "Tagesschau", groupTitle = "DE | Nachrichten", streamUrl = "http://x/1")
        val adult = ChannelEntity(providerId = 1, name = "Adult Nacht", groupTitle = "XXX", streamUrl = "http://x/2")
        assertEquals("DE", StreamingWorlds.detectLanguage(german).shortTag)
        assertTrue(StreamingWorlds.isAdultContent(adult.groupTitle, adult.name))
    }
}
