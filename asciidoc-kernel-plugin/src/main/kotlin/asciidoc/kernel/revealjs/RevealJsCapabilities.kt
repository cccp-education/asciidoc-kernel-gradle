package asciidoc.kernel.revealjs

/**
 * What a Reveal.js engine can prove, one flag per [RevealJsOption].
 *
 * A missing capability is never silently ignored: callers go through
 * [RevealJsRendererResolver.require] and receive an explicit refusal, and an
 * adapter rendering a partially supported request returns
 * [RevealJsOutcome.Degraded] instead of pretending success.
 */
data class RevealJsCapabilities(
    val theme: Boolean = true,
    val customCss: Boolean = true,
    val transition: Boolean = true,
    val slideNumber: Boolean = true,
    val controls: Boolean = true,
    val controlsLayout: Boolean = true,
    val history: Boolean = true,
    val fragmentInUrl: Boolean = true,
    val widthHeight: Boolean = true,
    val syntaxHighlighting: Boolean = true,
    val toc: Boolean = true,
    val icons: Boolean = true,
    val docInfo: Boolean = true,
    val assets: Boolean = true,
) {
    fun supports(option: RevealJsOption): Boolean =
        when (option) {
            RevealJsOption.THEME -> theme
            RevealJsOption.TRANSITION -> transition
            RevealJsOption.SLIDE_NUMBER -> slideNumber
            RevealJsOption.WIDTH_HEIGHT -> widthHeight
            RevealJsOption.CONTROLS -> controls
            RevealJsOption.CONTROLS_LAYOUT -> controlsLayout
            RevealJsOption.HISTORY -> history
            RevealJsOption.FRAGMENT_IN_URL -> fragmentInUrl
            RevealJsOption.CUSTOM_CSS -> customCss
            RevealJsOption.IMAGES_DIR -> assets
            RevealJsOption.SYNTAX_HIGHLIGHTING -> syntaxHighlighting
            RevealJsOption.TOC -> toc
            RevealJsOption.ICONS -> icons
            RevealJsOption.DOC_INFO -> docInfo
        }

    companion object {
        /** A full-support engine (the reference adapter). */
        val ALL: RevealJsCapabilities = RevealJsCapabilities()

        /** An engine that proves no option (a stub until it declares its support). */
        val NONE: RevealJsCapabilities =
            RevealJsCapabilities(
                theme = false,
                customCss = false,
                transition = false,
                slideNumber = false,
                controls = false,
                controlsLayout = false,
                history = false,
                fragmentInUrl = false,
                widthHeight = false,
                syntaxHighlighting = false,
                toc = false,
                icons = false,
                docInfo = false,
                assets = false,
            )

        /** Builds a snapshot supporting exactly [supported]. */
        fun of(vararg supported: RevealJsOption): RevealJsCapabilities {
            val set = supported.toSet()
            return RevealJsCapabilities(
                theme = RevealJsOption.THEME in set,
                customCss = RevealJsOption.CUSTOM_CSS in set,
                transition = RevealJsOption.TRANSITION in set,
                slideNumber = RevealJsOption.SLIDE_NUMBER in set,
                controls = RevealJsOption.CONTROLS in set,
                controlsLayout = RevealJsOption.CONTROLS_LAYOUT in set,
                history = RevealJsOption.HISTORY in set,
                fragmentInUrl = RevealJsOption.FRAGMENT_IN_URL in set,
                widthHeight = RevealJsOption.WIDTH_HEIGHT in set,
                syntaxHighlighting = RevealJsOption.SYNTAX_HIGHLIGHTING in set,
                toc = RevealJsOption.TOC in set,
                icons = RevealJsOption.ICONS in set,
                docInfo = RevealJsOption.DOC_INFO in set,
                assets = RevealJsOption.IMAGES_DIR in set,
            )
        }
    }
}
