package asciidoc.kernel.revealjs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RevealJsRendererResolverTest {
    private fun renderer(
        id: String,
        capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL,
    ): RevealJsRenderer =
        object : RevealJsRenderer {
            override val id: String = id
            override val capabilities: RevealJsCapabilities = capabilities

            override fun render(request: RevealJsRequest): RevealJsResult = RevealJsResult.degraded("not used by the resolver tests")
        }

    @Test
    fun `resolves an engine by id and exposes the ids`() {
        val asciidoctorj = renderer(RevealJsEngineIds.ASCIIDOCTORJ)
        val kmp = renderer(RevealJsEngineIds.ASCIIDOC_KMP)
        val resolver = RevealJsRendererResolver(listOf(asciidoctorj, kmp))

        assertSame(asciidoctorj, resolver.resolve(RevealJsEngineIds.ASCIIDOCTORJ))
        assertSame(kmp, resolver.resolve(RevealJsEngineIds.ASCIIDOC_KMP))
        assertEquals(setOf(RevealJsEngineIds.ASCIIDOCTORJ, RevealJsEngineIds.ASCIIDOC_KMP), resolver.ids())
    }

    @Test
    fun `the default engine is used when no id is supplied`() {
        val asciidoctorj = renderer(RevealJsEngineIds.ASCIIDOCTORJ)
        val resolver = RevealJsRendererResolver(listOf(asciidoctorj), defaultId = RevealJsEngineIds.ASCIIDOCTORJ)

        assertSame(asciidoctorj, resolver.resolve())
        assertSame(asciidoctorj, resolver.resolve(null))
    }

    @Test
    fun `rejects duplicate engine ids`() {
        assertFailsWith<IllegalArgumentException> {
            RevealJsRendererResolver(listOf(renderer("duplicate"), renderer("duplicate")))
        }
    }

    @Test
    fun `rejects a default engine that is not registered`() {
        assertFailsWith<IllegalArgumentException> {
            RevealJsRendererResolver(listOf(renderer(RevealJsEngineIds.ASCIIDOCTORJ)), defaultId = "missing")
        }
    }

    @Test
    fun `rejects an unknown engine id`() {
        val resolver = RevealJsRendererResolver(listOf(renderer(RevealJsEngineIds.ASCIIDOCTORJ)))

        val failure = assertFailsWith<RevealJsException> { resolver.resolve("missing") }
        assertTrue(failure.message.orEmpty().contains("missing"), "the error must name the unknown engine")
    }

    @Test
    fun `rejects an empty engine registry`() {
        val resolver = RevealJsRendererResolver(emptyList())

        assertFailsWith<RevealJsException> { resolver.resolve() }
    }

    @Test
    fun `require returns an engine that supports the option`() {
        val kmp =
            renderer(
                RevealJsEngineIds.ASCIIDOC_KMP,
                RevealJsCapabilities.of(RevealJsOption.THEME, RevealJsOption.TOC),
            )
        val resolver = RevealJsRendererResolver(listOf(kmp))

        assertSame(kmp, resolver.require(RevealJsOption.THEME))
    }

    @Test
    fun `require refuses an option the engine cannot prove`() {
        val kmp =
            renderer(
                RevealJsEngineIds.ASCIIDOC_KMP,
                RevealJsCapabilities.of(RevealJsOption.THEME),
            )
        val resolver = RevealJsRendererResolver(listOf(kmp))

        val failure = assertFailsWith<RevealJsException> { resolver.require(RevealJsOption.DOC_INFO) }
        assertTrue(failure.message.orEmpty().contains("DOC_INFO"), "the error must name the unsupported option")
        assertTrue(failure.message.orEmpty().contains(RevealJsEngineIds.ASCIIDOC_KMP))
    }

    @Test
    fun `supports delegates to the engine capabilities`() {
        val kmp = renderer(RevealJsEngineIds.ASCIIDOC_KMP, RevealJsCapabilities.NONE)

        assertEquals(false, kmp.supports(RevealJsOption.THEME))
        assertEquals(true, renderer(RevealJsEngineIds.ASCIIDOC_KMP).supports(RevealJsOption.THEME))
    }
}
