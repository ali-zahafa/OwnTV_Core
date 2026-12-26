package tv.own.owntv.core.parser

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class M3uAdultFlagParseTest {

    @Test
    fun `parses provider adult flags from extinf attributes and group-title`() = runBlocking {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 is-adult="1" group-title="Movies",Ordinary Title
            http://example.com/1.mp4
            #EXTINF:-1 adult="true" group-title="General",Another Title
            http://example.com/2.mp4
            #EXTINF:-1 censored="1" group-title="Live",Channel C
            http://example.com/3.ts
            #EXTINF:-1 age-rating="18+" group-title="Cinema",Late Movie
            http://example.com/4.mp4
            #EXTINF:-1 rating="NC-17" group-title="VOD",NC17 Film
            http://example.com/5.mp4
            #EXTINF:-1 group-title="XXX Adults 18+",Mislabelled
            http://example.com/6.ts
            #EXTINF:-1 group-title="Adult Swim",Rick and Morty
            http://example.com/7.ts
            #EXTINF:-1 is-adult="0" group-title="News",BBC World
            http://example.com/8.ts
        """.trimIndent()

        val entries = mutableListOf<M3uEntry>()
        M3uParser().parse(ByteArrayInputStream(playlist.toByteArray(Charsets.UTF_8))) {
            entries.add(it)
        }

        assertTrue("is-adult=1", entries[0].isAdult)
        assertTrue("adult=true", entries[1].isAdult)
        assertTrue("censored=1", entries[2].isAdult)
        assertTrue("age-rating=18+", entries[3].isAdult)
        assertTrue("rating=NC-17", entries[4].isAdult)
        assertTrue("group-title XXX Adults 18+", entries[5].isAdult)
        assertFalse("Adult Swim must stay safe", entries[6].isAdult)
        assertFalse("is-adult=0 News must stay safe", entries[7].isAdult)
    }
}
