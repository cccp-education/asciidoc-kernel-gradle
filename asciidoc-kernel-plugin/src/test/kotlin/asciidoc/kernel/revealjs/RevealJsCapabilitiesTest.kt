package asciidoc.kernel.revealjs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RevealJsCapabilitiesTest {
    @Test
    fun `a default capability snapshot supports every option`() {
        val capabilities = RevealJsCapabilities()

        RevealJsOption.entries.forEach { option ->
            assertTrue(capabilities.supports(option), "default capabilities must support $option")
        }
    }

    @Test
    fun `ALL supports every option`() {
        RevealJsOption.entries.forEach { option ->
            assertTrue(RevealJsCapabilities.ALL.supports(option))
        }
    }

    @Test
    fun `of enables exactly the listed options`() {
        val capabilities = RevealJsCapabilities.of(RevealJsOption.THEME, RevealJsOption.TOC)

        assertTrue(capabilities.supports(RevealJsOption.THEME))
        assertTrue(capabilities.supports(RevealJsOption.TOC))
        assertFalse(capabilities.supports(RevealJsOption.CUSTOM_CSS))
        assertFalse(capabilities.supports(RevealJsOption.DOC_INFO))
        assertFalse(capabilities.supports(RevealJsOption.WIDTH_HEIGHT))
    }

    @Test
    fun `NONE refuses every option`() {
        RevealJsOption.entries.forEach { option ->
            assertFalse(RevealJsCapabilities.NONE.supports(option))
        }
    }

    @Test
    fun `an explicit boolean flags are honoured`() {
        val capabilities =
            RevealJsCapabilities(
                theme = true,
                customCss = false,
                transition = true,
                slideNumber = false,
                controls = true,
                controlsLayout = false,
                history = false,
                fragmentInUrl = true,
                widthHeight = false,
                syntaxHighlighting = false,
                toc = true,
                icons = false,
                docInfo = false,
                assets = false,
            )

        assertEquals(
            listOf(
                RevealJsOption.THEME,
                RevealJsOption.TRANSITION,
                RevealJsOption.CONTROLS,
                RevealJsOption.FRAGMENT_IN_URL,
                RevealJsOption.TOC,
            ),
            RevealJsOption.entries.filter { capabilities.supports(it) },
        )
    }
}
