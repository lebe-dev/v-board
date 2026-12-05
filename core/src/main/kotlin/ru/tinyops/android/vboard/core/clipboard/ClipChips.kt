package ru.tinyops.android.vboard.core.clipboard

/**
 * A chip on the suggestion strip: what it shows and what a tap inserts (null for an image). [remote] is the id of
 * an item copied on another device, whose content is fetched on a tap.
 */
data class ClipChip(
    val kind: ClipKind,
    val label: String,
    val insert: String?,
    val remote: String? = null,
)

/** Builds the chips of the strip from the latest clipboard content. */
object ClipChips {
    const val MAX_CHIPS = 3

    private val whitespace = Regex("\\s+")

    fun of(
        payload: ClipPayload,
        showExtracted: Boolean,
    ): List<ClipChip> =
        when (payload) {
            is ClipPayload.Image -> listOf(ClipChip(ClipKind.IMAGE, "", null))
            is ClipPayload.Text -> textChips(payload.text, showExtracted)
        }

    /** One chip for an item from another device: its preview, or the name of the device for an image. */
    fun of(clip: RemoteClip): ClipChip =
        if (clip.image) {
            ClipChip(ClipKind.IMAGE, clip.device, insert = null, remote = clip.id)
        } else {
            ClipChip(ClipKind.TEXT, clip.preview.withoutProtocol(), insert = null, remote = clip.id)
        }

    private fun textChips(
        text: String,
        showExtracted: Boolean,
    ): List<ClipChip> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val items = if (showExtracted) ClipExtractor.extract(text) else emptyList()
        // A copied link, address or number alone is shown as what it is, once.
        items.singleOrNull()?.takeIf { it.value == trimmed }?.let { return listOf(chip(it, insert = text)) }
        val primary = ClipChip(ClipKind.TEXT, whitespace.replace(trimmed, " "), text)
        return (listOf(primary) + items.map { chip(it, it.value) }).take(MAX_CHIPS)
    }

    private fun chip(
        item: ClipItem,
        insert: String,
    ): ClipChip {
        val label = if (item.kind == ClipKind.LINK) item.value.withoutProtocol() else item.value
        return ClipChip(item.kind, label, insert)
    }
}

/** A link label keeps only its address: the protocol takes room on the strip and tells nothing new. */
private fun String.withoutProtocol(): String =
    if (scheme.containsMatchIn(this)) scheme.replace(this, "").trimEnd('/') else this

private val scheme = Regex("^(?i:https?://)(?i:www\\.)?|^(?i:www\\.)")
