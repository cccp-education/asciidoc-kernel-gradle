package asciidoc.kernel.revealjs

/**
 * One row of the declared Reveal.js capability matrix.
 *
 * Consumers (slider, hyperframes, document) read the matrix to choose an engine
 * and to refuse/annotate options explicitly — never to guess support.
 */
data class RevealJsCapabilityRow(
    val engineId: String,
    val isDefault: Boolean,
    val capabilities: RevealJsCapabilities,
) {
    val supportedOptions: List<RevealJsOption>
        get() = RevealJsOption.entries.filter { capabilities.supports(it) }

    val unsupportedOptions: List<RevealJsOption>
        get() = RevealJsOption.entries.filterNot { capabilities.supports(it) }

    val supportsSpeakerNotes: Boolean
        get() = capabilities.speakerNotes

    fun supports(option: RevealJsOption): Boolean = capabilities.supports(option)
}

/**
 * Declared capability matrix for the Reveal.js engines shipped by the kernel.
 *
 * The matrix is the machine-readable form of the contract documented by
 * `AK-SLD-1`: AsciidoctorJ is the full-support reference (default), while
 * `asciidoc-kmp` is an explicit opt-in with declared limitations (syntax
 * highlighting, TOC, icons, docinfo and speaker notes are unsupported and must
 * degrade with an actionable reason).
 */
object RevealJsCapabilityMatrix {
    const val DEFAULT_ENGINE_ID: String = RevealJsEngineIds.ASCIIDOCTORJ

    private val rows: List<RevealJsCapabilityRow> =
        listOf(
            RevealJsCapabilityRow(
                engineId = RevealJsEngineIds.ASCIIDOCTORJ,
                isDefault = true,
                capabilities = RevealJsCapabilities.ALL,
            ),
            RevealJsCapabilityRow(
                engineId = RevealJsEngineIds.ASCIIDOC_KMP,
                isDefault = false,
                capabilities =
                    RevealJsCapabilities(
                        syntaxHighlighting = false,
                        toc = false,
                        icons = false,
                        docInfo = false,
                        speakerNotes = false,
                    ),
            ),
        )

    fun rows(): List<RevealJsCapabilityRow> = rows

    fun row(engineId: String): RevealJsCapabilityRow =
        rows.firstOrNull { it.engineId == engineId }
            ?: throw RevealJsException("unknown Reveal.js engine '$engineId' (available: ${rows.map { it.engineId }})")

    fun defaultRow(): RevealJsCapabilityRow = row(DEFAULT_ENGINE_ID)

    fun supports(
        engineId: String,
        option: RevealJsOption,
    ): Boolean = row(engineId).supports(option)

    fun supportedOptions(engineId: String): List<RevealJsOption> = row(engineId).supportedOptions

    fun unsupportedOptions(engineId: String): List<RevealJsOption> = row(engineId).unsupportedOptions

    fun supportsSpeakerNotes(engineId: String): Boolean = row(engineId).supportsSpeakerNotes

    /** Engines that declare support for each option (deterministic row order). */
    fun supportedByOption(): Map<RevealJsOption, List<String>> =
        RevealJsOption.entries.associateWith { option ->
            rows.filter { it.supports(option) }.map { it.engineId }
        }

    /** Options declared by every registered engine. */
    fun commonOptions(): Set<RevealJsOption> =
        RevealJsOption.entries
            .filter { option -> rows.all { it.supports(option) } }
            .toSet()
}
