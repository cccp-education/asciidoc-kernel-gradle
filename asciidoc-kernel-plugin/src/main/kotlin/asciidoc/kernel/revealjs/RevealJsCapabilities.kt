package asciidoc.kernel.revealjs

/**
 * What a Reveal.js engine can prove, one flag per [RevealJsOption].
 *
 * A missing capability is never silently ignored: callers go through
 * [RevealJsRendererResolver.require] and receive an explicit refusal, and an
 * adapter rendering a partially supported request returns
 * [RevealJsOutcome.Degraded] instead of pretending success.
 */
public data class RevealJsCapabilities(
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
    val speakerNotes: Boolean = true,
    val assets: Boolean = true,
) {
    private val supportFlags: Map<RevealJsOption, Boolean> =
        mapOf(
            RevealJsOption.THEME to theme,
            RevealJsOption.TRANSITION to transition,
            RevealJsOption.SLIDE_NUMBER to slideNumber,
            RevealJsOption.WIDTH_HEIGHT to widthHeight,
            RevealJsOption.CONTROLS to controls,
            RevealJsOption.CONTROLS_LAYOUT to controlsLayout,
            RevealJsOption.HISTORY to history,
            RevealJsOption.FRAGMENT_IN_URL to fragmentInUrl,
            RevealJsOption.CUSTOM_CSS to customCss,
            RevealJsOption.IMAGES_DIR to assets,
            RevealJsOption.SYNTAX_HIGHLIGHTING to syntaxHighlighting,
            RevealJsOption.TOC to toc,
            RevealJsOption.ICONS to icons,
            RevealJsOption.DOC_INFO to docInfo,
        )

    public fun supports(option: RevealJsOption): Boolean = supportFlags.getValue(option)

    public companion object {
        /** A full-support engine (the reference adapter). */
        public val ALL: RevealJsCapabilities = RevealJsCapabilities()

        /** An engine that proves no option (a stub until it declares its support). */
        public val NONE: RevealJsCapabilities =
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
                speakerNotes = false,
                assets = false,
            )

        /** Builds a snapshot supporting exactly [supported]. */
        public fun of(vararg supported: RevealJsOption): RevealJsCapabilities {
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
                speakerNotes = true,
                assets = RevealJsOption.IMAGES_DIR in set,
            )
        }
    }
}
