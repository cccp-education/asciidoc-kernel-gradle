package asciidoc.kernel.revealjs

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Shared file handling for the Reveal.js renderers: the HTML file name derived
 * from the source path, and the asset delivery (bundled runtime first, consumer
 * assets overriding it, stable relative order).
 */
internal object RevealJsFiles {
    private const val IN_MEMORY_PATH = "<memory>"

    fun htmlFileName(path: String): String {
        if (path.isBlank() || path == IN_MEMORY_PATH) return "index.html"
        val name = File(path).name
        val base = name.substringBeforeLast('.', name)
        return if (base.isBlank()) "index.html" else "$base.html"
    }

    fun copyAssets(
        assetsDir: File?,
        outputDir: File,
    ): List<File> {
        val copied = sortedMapOf<String, File>()
        RevealJsRuntime.copyTo(outputDir).forEach { file ->
            copied[relativePath(outputDir, file)] = file
        }
        if (assetsDir != null && assetsDir.isDirectory) {
            val root = assetsDir.toPath()
            Files.walk(root).use { paths ->
                paths
                    .filter { Files.isRegularFile(it) }
                    .sorted()
                    .forEach { source ->
                        val relative = root.relativize(source)
                        val target = outputDir.toPath().resolve(relative)
                        Files.createDirectories(target.parent)
                        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING)
                        copied[relative.toString()] = target.toFile()
                    }
            }
        }
        return copied.values.toList()
    }

    private fun relativePath(
        outputDir: File,
        file: File,
    ): String = outputDir.toPath().relativize(file.toPath()).toString()
}
