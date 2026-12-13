package asciidoc.kernel.revealjs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RevealJsAttributeCatalogTest {
    @Test
    fun `every option maps to at least one non-blank attribute key`() {
        RevealJsOption.entries.forEach { option ->
            val keys = RevealJsAttributeCatalog.attributeKeys(option)
            assertTrue(keys.isNotEmpty(), "option $option must map to an attribute key")
            assertTrue(keys.all { it.isNotBlank() }, "option $option has a blank attribute key")
        }
    }

    @Test
    fun `width and height share one option and map to two keys`() {
        assertEquals(
            listOf("revealjs_width", "revealjs_height"),
            RevealJsAttributeCatalog.attributeKeys(RevealJsOption.WIDTH_HEIGHT),
        )
        assertEquals(listOf("revealjs_theme"), RevealJsAttributeCatalog.attributeKeys(RevealJsOption.THEME))
        assertEquals(listOf("docinfo"), RevealJsAttributeCatalog.attributeKeys(RevealJsOption.DOC_INFO))
    }

    @Test
    fun `default options render exactly the revealjs attribute surface`() {
        val attributes = RevealJsAttributeCatalog.attributes(RevealJsOptions())

        assertEquals("sky", attributes["revealjs_theme"])
        assertEquals("slide", attributes["revealjs_transition"])
        assertEquals("c/t", attributes["revealjs_slidenumber"])
        assertEquals("1408", attributes["revealjs_width"])
        assertEquals("792", attributes["revealjs_height"])
        assertEquals("true", attributes["revealjs_controls"])
        assertEquals("edges", attributes["revealjs_controlslayout"])
        assertEquals("true", attributes["revealjs_history"])
        assertEquals("true", attributes["revealjs_fragmentinurl"])
        assertEquals("coderay", attributes["source-highlighter"])
        assertEquals("left", attributes["toc"])
        assertEquals("font", attributes["icons"])
        assertEquals("shared", attributes["docinfo"])
        assertEquals(13, attributes.size)
    }

    @Test
    fun `optional custom css and images dir are omitted when null`() {
        val attributes = RevealJsAttributeCatalog.attributes(RevealJsOptions())

        assertFalse(attributes.containsKey("customcss"))
        assertFalse(attributes.containsKey("imagesdir"))
    }

    @Test
    fun `optional custom css and images dir are emitted when present`() {
        val attributes =
            RevealJsAttributeCatalog.attributes(
                RevealJsOptions(customCss = "talaria.css", imagesDir = "./images"),
            )

        assertEquals("talaria.css", attributes["customcss"])
        assertEquals("./images", attributes["imagesdir"])
        assertFalse(attributes.containsKey("revealjs_customtheme"))
    }

    @Test
    fun `booleans are rendered as lowercase strings`() {
        val attributes =
            RevealJsAttributeCatalog.attributes(
                RevealJsOptions(controls = false, history = false, fragmentInURL = false),
            )

        assertEquals("false", attributes["revealjs_controls"])
        assertEquals("false", attributes["revealjs_history"])
        assertEquals("false", attributes["revealjs_fragmentinurl"])
    }

    @Test
    fun `dynamic consumer attributes are never produced by the catalog`() {
        val attributes = RevealJsAttributeCatalog.attributes(RevealJsOptions())

        assertFalse(attributes.containsKey("build-gradle"))
        assertFalse(attributes.containsKey("endpoint-url"))
    }

    @Test
    fun `document-level attributes stay outside the option mapping`() {
        val attributes = RevealJsAttributeCatalog.attributes(RevealJsOptions())

        assertFalse(attributes.containsKey(RevealJsAttributeCatalog.CODERAY_CSS))
        assertFalse(attributes.containsKey(RevealJsAttributeCatalog.SETANCHORS))
        assertFalse(attributes.containsKey(RevealJsAttributeCatalog.IDPREFIX))
        assertFalse(attributes.containsKey(RevealJsAttributeCatalog.IDSEPARATOR))
    }

    @Test
    fun `catalog keys match the consumer constants`() {
        assertEquals("revealjs_theme", RevealJsAttributeCatalog.REVEALJS_THEME)
        assertEquals("revealjs_slidenumber", RevealJsAttributeCatalog.REVEALJS_SLIDENUMBER)
        assertEquals("revealjs_controlslayout", RevealJsAttributeCatalog.REVEALJS_CONTROLS_LAYOUT)
        assertEquals("revealjs_fragmentinurl", RevealJsAttributeCatalog.REVEALJS_FRAGMENT_IN_URL)
        assertEquals("source-highlighter", RevealJsAttributeCatalog.SOURCE_HIGHLIGHTER)
        assertEquals("imagesdir", RevealJsAttributeCatalog.IMAGESDIR)
    }
}
