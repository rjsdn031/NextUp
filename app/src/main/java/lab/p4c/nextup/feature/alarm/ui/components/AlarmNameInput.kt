package lab.p4c.nextup.feature.alarm.ui.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

private const val MAX_ALARM_NAME_LENGTH = 30

/** Limit the inserted text while preserving the existing text around the edit. */
internal fun limitAlarmNameInput(previous: TextFieldValue, proposed: TextFieldValue): TextFieldValue {
    if (proposed.text.length <= MAX_ALARM_NAME_LENGTH) return proposed

    val prefixLength = minOf(
        previous.text.commonPrefixWith(proposed.text).length,
        previous.selection.min,
    )
    val suffixLength = minOf(
        previous.text.substring(prefixLength).commonSuffixWith(proposed.text.substring(prefixLength)).length,
        previous.text.length - previous.selection.max,
    )
    val insertedEnd = proposed.text.length - suffixLength
    val available = (MAX_ALARM_NAME_LENGTH - prefixLength - suffixLength).coerceAtLeast(0)
    var keptEnd = minOf(prefixLength + available, insertedEnd)

    // Never leave half of an emoji/supplementary Unicode character at the boundary.
    if (keptEnd > prefixLength && keptEnd < proposed.text.length &&
        proposed.text[keptEnd - 1].isHighSurrogate() && proposed.text[keptEnd].isLowSurrogate()
    ) {
        keptEnd--
    }
    if (keptEnd == prefixLength) return previous

    val removedLength = insertedEnd - keptEnd
    fun adjustedOffset(offset: Int): Int = when {
        offset <= keptEnd -> offset
        offset <= insertedEnd -> keptEnd
        else -> offset - removedLength
    }
    fun adjustedRange(range: TextRange) = TextRange(adjustedOffset(range.start), adjustedOffset(range.end))

    return proposed.copy(
        text = proposed.text.removeRange(keptEnd, insertedEnd),
        selection = adjustedRange(proposed.selection),
        composition = proposed.composition?.let(::adjustedRange)?.takeUnless { it.collapsed },
    )
}
