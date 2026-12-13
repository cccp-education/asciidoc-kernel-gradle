package asciidoc.kernel.revealjs

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RevealJsResultTest {
    @Test
    fun `a rendered result exposes the html file and assets`() {
        val html = File("/tmp/revealjs/deck.html")
        val css = File("/tmp/revealjs/talaria.css")
        val result = RevealJsResult.rendered(html, listOf(css))

        assertTrue(result.isRendered)
        assertFalse(result.isDegraded)
        assertEquals(html, result.htmlFile)
        assertEquals(listOf(css), result.assets)
        assertEquals(null, result.degradationReason)
    }

    @Test
    fun `a degraded result carries the reason and may keep artifacts`() {
        val html = File("/tmp/revealjs/deck.html")
        val result = RevealJsResult.degraded("theme not supported", htmlFile = html)

        assertTrue(result.isDegraded)
        assertFalse(result.isRendered)
        assertEquals("theme not supported", result.degradationReason)
        assertEquals(html, result.htmlFile)
    }

    @Test
    fun `a degraded result may have no html file`() {
        val result = RevealJsResult.degraded("engine unavailable")

        assertEquals(null, result.htmlFile)
        assertEquals(emptyList(), result.assets)
    }

    @Test
    fun `rejects a degraded result without a reason`() {
        assertFailsWith<IllegalArgumentException> {
            RevealJsResult.degraded("   ")
        }
    }

    @Test
    fun `rejects a rendered result with a blank html path`() {
        assertFailsWith<IllegalArgumentException> {
            RevealJsResult.rendered(File(""))
        }
    }

    @Test
    fun `the outcome is the single source of truth`() {
        val html = File("/tmp/revealjs/deck.html")
        val outcome = RevealJsOutcome.Rendered(html)
        val result = RevealJsResult(outcome)

        assertEquals(outcome, result.outcome)
        assertEquals(html, result.htmlFile)
    }
}
