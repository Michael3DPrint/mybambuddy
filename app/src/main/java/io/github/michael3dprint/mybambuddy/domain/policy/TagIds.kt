package io.github.michael3dprint.mybambuddy.domain.policy

/** Tag and tray IDs as the app stores and compares them (design 33). */
object TagIds {
    private const val TRAY_UUID_LENGTH = 32

    /** Letters and digits only, upper case; empty for null. */
    fun clean(raw: String?): String = raw.orEmpty().filter { it.isLetterOrDigit() }.uppercase()

    /** True for a Bambu tray UUID: 32 characters and not all zeros. The slot sheet, the grams hint and WeightSyncRule use this one test. */
    fun isBambuTrayUuid(value: String): Boolean = value.length == TRAY_UUID_LENGTH && value.any { it != '0' }
}
