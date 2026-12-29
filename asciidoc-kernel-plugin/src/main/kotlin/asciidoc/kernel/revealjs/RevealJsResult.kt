package asciidoc.kernel.revealjs

import java.io.File

/**
 * The outcome of a Reveal.js rendering attempt. A renderer never throws for a
 * recoverable engine limitation: it returns [Rendered] on success or
 * [Degraded] with an actionable reason.
 */
public sealed interface RevealJsOutcome {
    public data class Rendered(
        val htmlFile: File,
        val assets: List<File> = emptyList(),
    ) : RevealJsOutcome {
        init {
            require(htmlFile.path.isNotBlank()) { "htmlFile path must not be blank" }
        }
    }

    public data class Degraded(
        val reason: String,
        val htmlFile: File? = null,
        val assets: List<File> = emptyList(),
    ) : RevealJsOutcome {
        init {
            require(reason.isNotBlank()) { "a degraded outcome must carry a reason" }
        }
    }
}

/** A thin, total wrapper over [RevealJsOutcome] with convenience accessors. */
public data class RevealJsResult(
    val outcome: RevealJsOutcome,
) {
    val isRendered: Boolean get() = outcome is RevealJsOutcome.Rendered

    val isDegraded: Boolean get() = outcome is RevealJsOutcome.Degraded

    val htmlFile: File?
        get() =
            when (val current = outcome) {
                is RevealJsOutcome.Rendered -> current.htmlFile
                is RevealJsOutcome.Degraded -> current.htmlFile
            }

    val assets: List<File>
        get() =
            when (val current = outcome) {
                is RevealJsOutcome.Rendered -> current.assets
                is RevealJsOutcome.Degraded -> current.assets
            }

    val degradationReason: String?
        get() = (outcome as? RevealJsOutcome.Degraded)?.reason

    public companion object {
        public fun rendered(
            htmlFile: File,
            assets: List<File> = emptyList(),
        ): RevealJsResult = RevealJsResult(RevealJsOutcome.Rendered(htmlFile, assets))

        public fun degraded(
            reason: String,
            htmlFile: File? = null,
            assets: List<File> = emptyList(),
        ): RevealJsResult = RevealJsResult(RevealJsOutcome.Degraded(reason, htmlFile, assets))
    }
}
