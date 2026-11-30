package io.github.michael3dprint.mybambuddy.standards

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks that what the documents point to exists (design 57): every relative link and image resolves to a file, every image has
 * alt text and stays small, and every file in `docs/images` is used by at least one document. Each failure names the file.
 */
class DocumentLinksTest {
    private val root = File("..").canonicalFile
    private val skipDirs = setOf(".git", "build", ".gradle", ".idea", ".kotlin", ".claude", "artifacts", "node_modules")
    private val imageDir = File(root, "docs/images")
    private val maxImageBytes = 40 * 1024
    private val markdownRef = Regex("""(!?)\[([^\]]*)]\(([^)\s]+)\)""")
    private val htmlImage = Regex("""<img\s[^>]*>""")

    /** A reference to a file from [doc]: where it points, whether it is an image, and its alt text (images only). */
    private data class Ref(val doc: File, val target: String, val image: Boolean, val alt: String?)

    private fun documents() = root.walkTopDown().onEnter { it.name !in skipDirs }.filter { it.isFile && it.extension == "md" }.toList()

    private fun isLocal(target: String) = !target.startsWith("http://") &&
        !target.startsWith("https://") &&
        !target.startsWith("mailto:") &&
        !target.startsWith("#")

    private fun withoutCode(text: String): String {
        var inFence = false
        return text.lines().joinToString("\n") { line ->
            val fence = line.trim().startsWith("```")
            if (fence) inFence = !inFence
            if (inFence || fence) "" else line.replace(Regex("`[^`]*`"), "``")
        }
    }

    private fun attribute(tag: String, name: String) = Regex("""$name="([^"]*)"""").find(tag)?.groupValues?.get(1)

    private fun refs(doc: File): List<Ref> {
        val text = withoutCode(doc.readText())
        val md = markdownRef.findAll(text).map {
            Ref(doc, it.groupValues[3].substringBefore('#'), it.groupValues[1] == "!", it.groupValues[2])
        }
        val html = htmlImage.findAll(text).map { Ref(doc, attribute(it.value, "src").orEmpty(), true, attribute(it.value, "alt")) }
        return (md + html).filter { isLocal(it.target) && it.target.isNotEmpty() }.toList()
    }

    private fun resolve(ref: Ref) = File(ref.doc.parentFile, ref.target).canonicalFile

    private fun name(doc: File) = doc.relativeTo(root).path

    @Test
    fun `every relative link and image points to a file that exists`() {
        val missing = documents().flatMap { doc -> refs(doc).filter { !resolve(it).exists() }.map { "${name(doc)}: ${it.target}" } }
        assertTrue("Links to files that do not exist (design 57):\n" + missing.joinToString("\n"), missing.isEmpty())
    }

    @Test
    fun `every image has alt text and stays small`() {
        val bad = documents().flatMap { doc ->
            refs(doc).filter { it.image }.mapNotNull {
                val file = resolve(it)
                when {
                    it.alt.isNullOrBlank() -> "${name(doc)}: ${it.target} has no alt text"
                    file.exists() && file.length() > maxImageBytes -> "${name(doc)}: ${it.target} is over ${maxImageBytes / 1024} KB"
                    file.exists() && file.extension !in setOf("svg", "png") -> "${name(doc)}: ${it.target} is not svg or png"
                    else -> null
                }
            }
        }
        assertTrue("Images that break the rules (design 57):\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun `every file in docs images is used by a document`() {
        val used = documents().flatMap { doc -> refs(doc).filter { it.image }.map { resolve(it) } }.toSet()
        val orphans = imageDir.listFiles().orEmpty().filter { it.isFile && it.canonicalFile !in used }.map { it.name }
        assertTrue("Images no document uses (design 57): $orphans", orphans.isEmpty())
    }
}
