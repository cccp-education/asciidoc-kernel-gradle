package asciidoc.kernel

import java.io.File

/** A 1-based source position; [column] is 0 when the engine does not provide it. */
public data class SourceLocation(
    val path: String,
    val line: Int,
    val column: Int = 0,
)

/** What an engine can do. The resolver refuses an operation it cannot prove. */
public enum class AsciiDocCapability {
    READER,
    INCLUDES,
    SOURCE_LOCATIONS,
    HTML,
    PDF,
    EPUB,
    PLUGINS,
}

/**
 * Block attribute-line metadata: `[style,pos2,key=value]`, `[#id.role%option]`
 * and the title line above a block. This is the neutral carrier of the DSL
 * (`[NOTE.speaker]`, `[.hyperframes-background]`, `[%step]`).
 */
public data class BlockMetadata(
    val style: String? = null,
    val id: String? = null,
    val roles: List<String> = emptyList(),
    val options: List<String> = emptyList(),
    val title: String? = null,
    val named: Map<String, String> = emptyMap(),
)

public sealed interface AsciiDocInline

public data class InlineText(
    val text: String,
) : AsciiDocInline

public data class InlineSpan(
    val variant: String,
    val children: List<AsciiDocInline>,
) : AsciiDocInline

public data class InlineLink(
    val target: String,
    val label: List<AsciiDocInline> = emptyList(),
) : AsciiDocInline

public data class InlineRef(
    val target: String,
    val label: List<AsciiDocInline> = emptyList(),
) : AsciiDocInline

public data class InlineMacro(
    val name: String,
    val target: String,
    val attributes: Map<String, String> = emptyMap(),
) : AsciiDocInline

public data object InlineLineBreak : AsciiDocInline

public sealed interface AsciiDocBlock {
    public val metadata: BlockMetadata?
    public val location: SourceLocation?
}

public data class AsciiDocSection(
    val level: Int,
    val title: List<AsciiDocInline>,
    val blocks: List<AsciiDocBlock>,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocParagraph(
    val inlines: List<AsciiDocInline>,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocListing(
    val text: String,
    val language: String? = null,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocLiteral(
    val text: String,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocList(
    val ordered: Boolean,
    val items: List<List<AsciiDocInline>>,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocDescriptionList(
    val items: List<Item>,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock {
    public data class Item(
        val terms: List<List<AsciiDocInline>>,
        val description: List<AsciiDocInline> = emptyList(),
        val blocks: List<AsciiDocBlock> = emptyList(),
    )
}

public data class AsciiDocTable(
    val header: List<List<AsciiDocInline>> = emptyList(),
    val rows: List<List<List<AsciiDocInline>>> = emptyList(),
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocAdmonition(
    val kind: String,
    val blocks: List<AsciiDocBlock>,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

/** A generic container: open, example, sidebar, quote, verse, ... */
public data class AsciiDocContainer(
    val kind: String,
    val blocks: List<AsciiDocBlock>,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocImage(
    val target: String,
    val attributes: Map<String, String> = emptyMap(),
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocBreak(
    val kind: String,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocComment(
    val text: String,
    override val location: SourceLocation? = null,
) : AsciiDocBlock {
    override val metadata: BlockMetadata? get() = null
}

public data class AsciiDocUnknownBlock(
    val name: String,
    val text: String,
    override val metadata: BlockMetadata? = null,
    override val location: SourceLocation? = null,
) : AsciiDocBlock

public data class AsciiDocDocument(
    val title: String? = null,
    val authors: List<String> = emptyList(),
    val attributes: Map<String, String> = emptyMap(),
    val blocks: List<AsciiDocBlock> = emptyList(),
)

/** The source to read, plus the include base used by the engine. */
public data class AsciiDocSource(
    val text: String,
    val path: String = "<memory>",
    val baseDir: File? = null,
    val attributes: Map<String, String> = emptyMap(),
)

/** Resolves an `include::path[]` relative to the caller's policy. */
public fun interface IncludeResolver {
    public fun resolve(path: String): String?
}

public data class AsciiDocReadOptions(
    val attributes: Map<String, String> = emptyMap(),
    val includeResolver: IncludeResolver? = null,
    val baseDir: File? = null,
)

public enum class AsciiDocDiagnosticSeverity { INFO, WARNING, ERROR }

public data class AsciiDocDiagnostic(
    val severity: AsciiDocDiagnosticSeverity,
    val location: SourceLocation?,
    val message: String,
)

public data class AsciiDocResult(
    val document: AsciiDocDocument,
    val diagnostics: List<AsciiDocDiagnostic> = emptyList(),
)

public class AsciiDocEngineException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

/**
 * The engine port. An implementation must not leak its parser/renderer types
 * through this interface; callers only see the neutral model.
 */
public interface AsciiDocEngine {
    public val id: String
    public val capabilities: Set<AsciiDocCapability>

    public fun read(
        source: AsciiDocSource,
        options: AsciiDocReadOptions = AsciiDocReadOptions(),
    ): AsciiDocResult

    public fun supports(capability: AsciiDocCapability): Boolean = capability in capabilities
}

/**
 * Selects an engine by id, exposing the capability check so an unsupported
 * operation fails explicitly (never a silent degradation).
 */
public class AsciiDocEngineResolver(
    engines: List<AsciiDocEngine>,
    private val defaultId: String? = null,
) {
    private val byId = engines.associateBy { it.id }

    init {
        require(byId.size == engines.size) { "engine ids must be unique: ${engines.map { it.id }}" }
        require(defaultId == null || byId.containsKey(defaultId)) {
            "default engine '$defaultId' is not registered (available: ${byId.keys})"
        }
    }

    public fun ids(): Set<String> = byId.keys

    public fun resolve(id: String? = null): AsciiDocEngine {
        val selected =
            id ?: defaultId ?: byId.keys.firstOrNull()
                ?: throw AsciiDocEngineException("no AsciiDoc engine is registered")
        return byId[selected]
            ?: throw AsciiDocEngineException("unknown AsciiDoc engine '$selected' (available: ${byId.keys})")
    }

    public fun require(
        capability: AsciiDocCapability,
        id: String? = null,
    ): AsciiDocEngine {
        val engine = resolve(id)
        if (!engine.supports(capability)) {
            throw AsciiDocEngineException(
                "engine '${engine.id}' does not support ${capability.name} " +
                    "(capabilities: ${engine.capabilities.map { it.name }})",
            )
        }
        return engine
    }
}

/** Concatenated plain text of a neutral inline tree. */
public fun List<AsciiDocInline>.plainText(): String =
    buildString {
        fun visit(inlines: List<AsciiDocInline>) {
            inlines.forEach { inline ->
                when (inline) {
                    is InlineText -> append(inline.text)
                    is InlineSpan -> visit(inline.children)
                    is InlineLink -> if (inline.label.isEmpty()) append(inline.target) else visit(inline.label)
                    is InlineRef -> if (inline.label.isEmpty()) append(inline.target) else visit(inline.label)
                    is InlineMacro -> append("${inline.name}:${inline.target}[]")
                    InlineLineBreak -> append('\n')
                }
            }
        }
        visit(this@plainText)
    }
