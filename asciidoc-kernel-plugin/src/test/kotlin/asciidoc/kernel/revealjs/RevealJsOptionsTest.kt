package asciidoc.kernel.revealjs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RevealJsOptionsTest {
    @Test
    fun `defaults mirror the slider consumer`() {
        val options = RevealJsOptions()

        assertEquals("sky", options.theme)
        assertEquals("slide", options.transition)
        assertEquals("c/t", options.slideNumber)
        assertEquals(1408, options.width)
        assertEquals(792, options.height)
        assertEquals(true, options.controls)
        assertEquals("edges", options.controlsLayout)
        assertEquals(true, options.history)
        assertEquals(true, options.fragmentInURL)
        assertEquals(null, options.customCss)
        assertEquals(null, options.imagesDir)
        assertEquals("coderay", options.syntaxHighlighter)
        assertEquals("left", options.toc)
        assertEquals("font", options.icons)
        assertEquals("shared", options.docInfo)
    }

    @Test
    fun `rejects a non-positive width or height`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(width = 0) }
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(width = -1408) }
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(height = 0) }
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(height = -792) }
    }

    @Test
    fun `rejects an unknown transition`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(transition = "warp") }
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(transition = "SLIDE") }
    }

    @Test
    fun `accepts every supported transition`() {
        listOf("none", "fade", "slide", "convex", "concave", "zoom").forEach { transition ->
            assertEquals(transition, RevealJsOptions(transition = transition).transition)
        }
    }

    @Test
    fun `rejects an unknown slide number`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(slideNumber = "bottom") }
    }

    @Test
    fun `accepts every supported slide number`() {
        listOf("false", "true", "h.v", "h/v", "c", "c/t", "t").forEach { slideNumber ->
            assertEquals(slideNumber, RevealJsOptions(slideNumber = slideNumber).slideNumber)
        }
    }

    @Test
    fun `rejects an unknown controls layout`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(controlsLayout = "center") }
    }

    @Test
    fun `accepts both supported controls layouts`() {
        listOf("bottom-right", "edges").forEach { layout ->
            assertEquals(layout, RevealJsOptions(controlsLayout = layout).controlsLayout)
        }
    }

    @Test
    fun `rejects a blank theme`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(theme = "") }
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(theme = "   ") }
    }

    @Test
    fun `rejects a whitespace-only custom css`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(customCss = "   ") }
    }

    @Test
    fun `rejects a whitespace-only images dir`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(imagesDir = "   ") }
    }

    @Test
    fun `rejects a whitespace-only syntax highlighter`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(syntaxHighlighter = "   ") }
    }

    @Test
    fun `an empty syntax highlighter disables highlighting`() {
        assertEquals("", RevealJsOptions(syntaxHighlighter = "").syntaxHighlighter)
    }

    @Test
    fun `rejects an unknown toc placement`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(toc = "center") }
    }

    @Test
    fun `accepts every supported toc placement including the empty value`() {
        listOf("", "auto", "left", "right", "preamble", "macro").forEach { toc ->
            assertEquals(toc, RevealJsOptions(toc = toc).toc)
        }
    }

    @Test
    fun `rejects an unknown icons mode`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(icons = "svg") }
    }

    @Test
    fun `accepts font image and empty icons modes`() {
        listOf("font", "image", "").forEach { icons ->
            assertEquals(icons, RevealJsOptions(icons = icons).icons)
        }
    }

    @Test
    fun `rejects an unknown docinfo mode`() {
        assertFailsWith<IllegalArgumentException> { RevealJsOptions(docInfo = "both") }
    }

    @Test
    fun `accepts every supported docinfo mode`() {
        listOf("", "shared", "private", "shared-head").forEach { docInfo ->
            assertEquals(docInfo, RevealJsOptions(docInfo = docInfo).docInfo)
        }
    }

    @Test
    fun `copy changes only the supplied option`() {
        val base = RevealJsOptions()
        val overridden = base.copy(theme = "black", customCss = "talaria.css")

        assertEquals("black", overridden.theme)
        assertEquals("talaria.css", overridden.customCss)
        assertEquals("slide", overridden.transition)
        assertEquals("sky", base.theme)
        assertEquals(null, base.customCss)
    }
}
