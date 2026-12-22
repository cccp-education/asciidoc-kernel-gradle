package asciidoc.kernel.revealjs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RevealJsCapabilityMatrixTest {
    @Test
    fun `asciidoctorj is the default full-support reference`() {
        val row = RevealJsCapabilityMatrix.defaultRow()

        assertEquals(RevealJsEngineIds.ASCIIDOCTORJ, row.engineId)
        assertTrue(row.isDefault)
        assertEquals(RevealJsOption.entries.toList(), row.supportedOptions)
        assertTrue(row.supportsSpeakerNotes)
    }

    @Test
    fun `asciidoc-kmp declares every documented limitation`() {
        val row = RevealJsCapabilityMatrix.row(RevealJsEngineIds.ASCIIDOC_KMP)

        assertFalse(row.isDefault)
        assertFalse(row.supports(RevealJsOption.SYNTAX_HIGHLIGHTING))
        assertFalse(row.supports(RevealJsOption.TOC))
        assertFalse(row.supports(RevealJsOption.ICONS))
        assertFalse(row.supports(RevealJsOption.DOC_INFO))
        assertFalse(row.supportsSpeakerNotes)
        assertTrue(row.supports(RevealJsOption.THEME))
        assertTrue(row.supports(RevealJsOption.CUSTOM_CSS))
        assertTrue(row.supports(RevealJsOption.IMAGES_DIR))
    }

    @Test
    fun `matrix rows match the runtime capabilities of the shipped adapters`() {
        assertEquals(RevealJsCapabilities.ALL, RevealJsCapabilityMatrix.defaultRow().capabilities)
        assertEquals(
            AsciidocKmpRevealJsRenderer().capabilities,
            RevealJsCapabilityMatrix.row(RevealJsEngineIds.ASCIIDOC_KMP).capabilities,
        )
    }

    @Test
    fun `supportedByOption and commonOptions are deterministic`() {
        val supportedBy = RevealJsCapabilityMatrix.supportedByOption()

        assertEquals(listOf(RevealJsEngineIds.ASCIIDOCTORJ), supportedBy.getValue(RevealJsOption.TOC))
        assertEquals(
            listOf(RevealJsEngineIds.ASCIIDOCTORJ, RevealJsEngineIds.ASCIIDOC_KMP),
            supportedBy.getValue(RevealJsOption.THEME),
        )
        assertTrue(RevealJsCapabilityMatrix.commonOptions().contains(RevealJsOption.THEME))
        assertFalse(RevealJsCapabilityMatrix.commonOptions().contains(RevealJsOption.TOC))
    }

    @Test
    fun `unknown engine is rejected explicitly`() {
        val failure =
            assertFailsWith<RevealJsException> {
                RevealJsCapabilityMatrix.row("unknown-engine")
            }
        assertTrue(failure.message.orEmpty().contains("unknown-engine"))
    }
}
