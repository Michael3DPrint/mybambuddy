package io.github.michael3dprint.mybambuddy.standards

/** The rules for the app version number and its release record in `CHANGELOG.md` (design 54). Pure, so each rule is tested on small samples. */
object VersionRules {
    private const val PART_MAX = 99
    private const val MAJOR_STEP = 10000
    private const val MINOR_STEP = 100
    private val number = Regex("""(0|[1-9]\d?)\.(0|[1-9]\d?)\.(0|[1-9]\d?)""")
    private val sectionHeading = Regex("""^## (\S+)\s*$""", RegexOption.MULTILINE)

    /** A version as three whole numbers. */
    data class Version(val major: Int, val minor: Int, val patch: Int) {
        /** The text form, for example "0.1.0". */
        override fun toString() = "$major.$minor.$patch"
    }

    /** The version in [text], or null unless it is three numbers from 0 to 99 separated by dots, with no leading zero and no suffix. */
    fun parse(text: String): Version? {
        val parts = number.matchEntire(text)?.groupValues?.drop(1)?.map { it.toInt() } ?: return null
        return parts.takeIf { all -> all.all { it <= PART_MAX } }?.let { (major, minor, patch) -> Version(major, minor, patch) }
    }

    /** The Android version code: MAJOR times 10000 plus MINOR times 100 plus PATCH. */
    fun code(version: Version): Int = version.major * MAJOR_STEP + version.minor * MINOR_STEP + version.patch

    /** True when [a] is a higher version than [b], compared part by part. */
    fun isAbove(a: Version, b: Version): Boolean = code(a) > code(b)

    /** What is wrong with [changelog] for the [current] version; empty when the newest section is the current version and the order is strict. */
    fun changelogProblems(current: Version, changelog: String): List<String> {
        val headings = sectionHeading.findAll(changelog).map { it.groupValues[1] }.toList()
        val versions = headings.map { parse(it) }
        return buildList {
            headings.filterIndexed { i, _ -> versions[i] == null }.forEach { add("Changelog heading is not a version: $it") }
            val valid = versions.filterNotNull()
            if (valid.isEmpty()) {
                add("The changelog has no version section")
            } else if (valid.first() !=
                current
            ) {
                add("The newest changelog section is ${valid.first()}, not $current")
            }
            valid.zipWithNext().filterNot { (a, b) ->
                isAbove(a, b)
            }.forEach { (a, b) -> add("Changelog sections are not in descending order: $a before $b") }
        }
    }
}
