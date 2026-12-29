package asciidoc.kernel.revealjs

/**
 * The Reveal.js rendering port. An implementation must not leak its engine
 * types through this interface: callers only see the neutral request/result.
 *
 * This is a regular interface (not a `fun interface`) because it carries both
 * the `id`/`capabilities` state and the `render` operation, mirroring the
 * `AsciiDocEngine` reader port of the kernel.
 */
public interface RevealJsRenderer {
    public val id: String
    public val capabilities: RevealJsCapabilities

    public fun render(request: RevealJsRequest): RevealJsResult

    public fun supports(option: RevealJsOption): Boolean = capabilities.supports(option)
}

/** Raised by the resolver when an engine or an option cannot be proved. */
public class RevealJsException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

/** Stable engine identifiers exposed by the contract. */
public object RevealJsEngineIds {
    public const val ASCIIDOCTORJ: String = "asciidoctorj"
    public const val ASCIIDOC_KMP: String = "asciidoc-kmp"
    public const val ASCIIDOCTOR_GRADLE: String = "asciidoctor-gradle"
}

/**
 * Selects a renderer by id and refuses an option the selected engine cannot
 * prove (never a silent degradation). Mirrors `AsciiDocEngineResolver`.
 */
public class RevealJsRendererResolver(
    renderers: List<RevealJsRenderer>,
    private val defaultId: String? = null,
) {
    private val byId = renderers.associateBy { it.id }

    init {
        require(renderers.all { it.id.isNotBlank() }) { "renderer ids must not be blank" }
        require(byId.size == renderers.size) { "renderer ids must be unique: ${renderers.map { it.id }}" }
        require(defaultId == null || byId.containsKey(defaultId)) {
            "default renderer '$defaultId' is not registered (available: ${byId.keys})"
        }
    }

    public fun ids(): Set<String> = byId.keys

    public fun resolve(id: String? = null): RevealJsRenderer {
        val selected =
            id ?: defaultId ?: byId.keys.firstOrNull()
                ?: throw RevealJsException("no Reveal.js renderer is registered")
        return byId[selected]
            ?: throw RevealJsException("unknown Reveal.js renderer '$selected' (available: ${byId.keys})")
    }

    public fun require(
        option: RevealJsOption,
        id: String? = null,
    ): RevealJsRenderer {
        val renderer = resolve(id)
        if (!renderer.supports(option)) {
            throw RevealJsException(
                "renderer '${renderer.id}' does not support ${option.name} " +
                    "(capabilities: ${renderer.capabilities})",
            )
        }
        return renderer
    }
}
