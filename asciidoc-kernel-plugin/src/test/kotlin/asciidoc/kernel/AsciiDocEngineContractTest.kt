package asciidoc.kernel

import asciidoc.kernel.engine.AsciidocKmpEngine
import asciidoc.kernel.engine.AsciidoctorJEngine
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The engine contract: both adapters must expose the same neutral structure,
 * metadata (style/roles/options) and source coverage for the same fixture.
 *
 * Exact inline rendering is intentionally not compared yet: the readers are a
 * phase-1 contract (structure + metadata + locations), while the renderers stay
 * engine-specific.
 */
class AsciiDocEngineContractTest {
    private val engines = listOf(AsciidoctorJEngine(), AsciidocKmpEngine())

    private fun fixture(name: String): File {
        val url =
            requireNotNull(javaClass.classLoader.getResource("fixtures/$name")) {
                "fixture '$name' not found"
            }
        return File(url.toURI())
    }

    private fun read(
        engine: AsciiDocEngine,
        file: File,
    ): AsciiDocResult {
        val dir = file.parentFile
        return engine.read(
            AsciiDocSource(text = file.readText(), path = file.path, baseDir = dir),
            AsciiDocReadOptions(baseDir = dir),
        )
    }

    @Test
    fun `both engines expose the same structural contract`() {
        val file = fixture("kernel-fixture.adoc")
        val shapes = engines.associate { engine -> engine.id to shape(read(engine, file).document.blocks) }

        assertEquals(
            shapes["asciidoctorj"],
            shapes["asciidoc-kmp"],
            "engine structural drift:\n${shapes.entries.joinToString("\n") { "${it.key}:\n${it.value.joinToString("\n")}" }}",
        )
    }

    @Test
    fun `both engines resolve includes and keep source locations`() {
        val file = fixture("kernel-fixture.adoc")
        engines.forEach { engine ->
            val result = read(engine, file)
            val locations = collectLocations(result.document.blocks)
            assertTrue(
                locations.any { it.path.endsWith("kernel-fixture.adoc") },
                "${engine.id} must expose source locations",
            )
            assertTrue(
                locations.any { it.path.endsWith("included.adoc") },
                "${engine.id} must expose the included source file",
            )
        }
    }

    @Test
    fun `the resolver selects by id and refuses an unsupported capability`() {
        val resolver = AsciiDocEngineResolver(engines, defaultId = "asciidoctorj")

        assertEquals("asciidoctorj", resolver.resolve().id)
        assertEquals("asciidoc-kmp", resolver.resolve("asciidoc-kmp").id)
        assertFailsWith<AsciiDocEngineException> { resolver.resolve("missing") }

        val readerOnly =
            object : AsciiDocEngine {
                override val id: String = "reader-only"
                override val capabilities: Set<AsciiDocCapability> = setOf(AsciiDocCapability.READER)

                override fun read(
                    source: AsciiDocSource,
                    options: AsciiDocReadOptions,
                ): AsciiDocResult = AsciiDocResult(AsciiDocDocument())
            }
        assertFailsWith<AsciiDocEngineException> {
            AsciiDocEngineResolver(listOf(readerOnly), "reader-only")
                .require(AsciiDocCapability.PDF)
        }
    }

    @Test
    fun `the real workspace decks are readable by both engines`() {
        val dir = File("../../../../office/slides/misc")
        assumeTrue(dir.isDirectory, "workspace decks not reachable at ${dir.absolutePath}")
        val decks =
            dir
                .listFiles { file -> file.isFile && file.extension == "adoc" }
                .orEmpty()
                .sortedBy { it.name }
                .take(5)
        assumeTrue(decks.isNotEmpty(), "no deck found in ${dir.absolutePath}")

        decks.forEach { deck ->
            engines.forEach { engine ->
                val result = read(engine, deck)
                assertTrue(
                    result.document.blocks.isNotEmpty(),
                    "${engine.id} produced no block for ${deck.name}",
                )
            }
        }
    }

    @Test
    fun `both engines project the same author text on titles and paragraphs`() {
        val source =
            """
            == L'atelier d'application

            Un concepteur d'application chevronné.

            Le pattern “QQOQCP” est cité.

            Un attribut {product} non résolu.
            """.trimIndent()

        val projections =
            engines.associate { engine ->
                val result =
                    engine.read(
                        AsciiDocSource(text = source, path = "deck.adoc"),
                        AsciiDocReadOptions(),
                    )
                engine.id to projection(result.document.blocks)
            }

        assertEquals(
            projections["asciidoctorj"],
            projections["asciidoc-kmp"],
            "author-text drift:\nasciidoctorj: ${projections["asciidoctorj"]}\nasciidoc-kmp: ${projections["asciidoc-kmp"]}",
        )
    }

    private fun projection(blocks: List<AsciiDocBlock>): List<String> =
        blocks.flatMap { block ->
            when (block) {
                is AsciiDocSection -> listOf("title:${block.title.plainText().trim()}") + projection(block.blocks)
                is AsciiDocParagraph -> listOf("para:${block.inlines.plainText().trim()}")
                is AsciiDocContainer -> projection(block.blocks)
                is AsciiDocAdmonition -> projection(block.blocks)
                is AsciiDocDescriptionList -> block.items.flatMap { projection(it.blocks) }
                else -> emptyList()
            }
        }

    private fun shape(blocks: List<AsciiDocBlock>): List<String> =
        blocks.flatMap { block ->
            val head =
                when (block) {
                    is AsciiDocSection -> "section:${block.level}:${block.title.plainText().trim()}"
                    is AsciiDocParagraph -> "paragraph${meta(block.metadata)}"
                    is AsciiDocListing -> "listing:${block.language.orEmpty()}${meta(block.metadata)}"
                    is AsciiDocLiteral -> "literal${meta(block.metadata)}"
                    is AsciiDocList -> "list:${block.ordered}${meta(block.metadata)}"
                    is AsciiDocDescriptionList -> "dlist${meta(block.metadata)}"
                    is AsciiDocTable -> "table:${block.header.size}/${block.rows.size}"
                    is AsciiDocAdmonition -> "admonition${meta(block.metadata)}"
                    is AsciiDocContainer -> "container:${block.kind}${meta(block.metadata)}"
                    is AsciiDocImage -> "image:${block.target}${meta(block.metadata)}"
                    is AsciiDocBreak -> "break:${block.kind}"
                    is AsciiDocComment -> "comment"
                    is AsciiDocUnknownBlock -> "unknown:${block.name}${meta(block.metadata)}"
                }
            val children =
                when (block) {
                    is AsciiDocSection -> shape(block.blocks)
                    is AsciiDocAdmonition -> shape(block.blocks)
                    is AsciiDocContainer -> shape(block.blocks)
                    is AsciiDocDescriptionList -> block.items.flatMap { shape(it.blocks) }
                    else -> emptyList()
                }
            listOf(head) + children
        }

    private fun meta(metadata: BlockMetadata?): String {
        if (metadata == null) return ""
        return ":style=${metadata.style.orEmpty()}:roles=${metadata.roles.sorted()}:options=${metadata.options.sorted()}"
    }

    private fun collectLocations(blocks: List<AsciiDocBlock>): List<SourceLocation> =
        blocks.flatMap { block ->
            val children =
                when (block) {
                    is AsciiDocSection -> collectLocations(block.blocks)
                    is AsciiDocAdmonition -> collectLocations(block.blocks)
                    is AsciiDocContainer -> collectLocations(block.blocks)
                    is AsciiDocDescriptionList -> block.items.flatMap { collectLocations(it.blocks) }
                    else -> emptyList()
                }
            listOfNotNull(block.location) + children
        }
}
