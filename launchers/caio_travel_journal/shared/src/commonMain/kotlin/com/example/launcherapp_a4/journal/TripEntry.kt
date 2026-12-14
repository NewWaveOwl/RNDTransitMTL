package com.example.launcherapp_a4.journal

/**
 * One trip from RND Transit's history, as shown in the journal.
 *
 * @property endedAtMillis When the trip was completed or cancelled, in UTC milliseconds since 1970-01-01.
 * @property rating The overall review score (1-5), or null when the trip was not reviewed.
 */
data class TripEntry(
  val endedAtMillis: Long,
  val cancelled: Boolean,
  val title: String,
  val from: String,
  val to: String,
  val transports: String,
  val rating: Int?,
)

/** First record of every history reply sent by RND Transit's `launch/history/confirm` screen. */
const val HISTORY_PAYLOAD_PREFIX = "RNDHISTORY"

/**
 * Reads the history reply sent by RND Transit.
 *
 * The reply is `RNDHISTORY` followed by one `;`-separated record per trip:
 * `endedAtMillis|C or X|title|from|to|transports|rating`.
 * RND Transit strips `| ; & # % +` from the text fields, so the reply survives a URL on Web.
 * Browsers may still percent-encode it (for example `é` or `|`), so it is decoded first.
 *
 * @return The trips, or null when [raw] is not a history reply (for example a cancel message).
 */
fun parseHistoryPayload(raw: String): List<TripEntry>? {
  val records = percentDecode(raw.trim()).split(';')
  if (records.first().trim() != HISTORY_PAYLOAD_PREFIX) return null

  return records.drop(1).mapNotNull { record ->
    val fields = record.split('|').map { it.trim() }
    val endedAt = fields.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
    TripEntry(
      endedAtMillis = endedAt,
      cancelled = fields.getOrNull(1) == "X",
      title = fields.getOrNull(2).orEmpty().ifBlank { "Untitled trip" },
      from = fields.getOrNull(3).orEmpty(),
      to = fields.getOrNull(4).orEmpty(),
      transports = fields.getOrNull(5).orEmpty(),
      rating = fields.getOrNull(6)?.toIntOrNull(),
    )
  }
}

/** Decodes `%XX` escapes as UTF-8. Anything that is not a valid escape is kept as it is. */
internal fun percentDecode(text: String): String {
  if ('%' !in text) return text
  val out = StringBuilder()
  val bytes = ArrayList<Byte>()
  fun flushBytes() {
    if (bytes.isNotEmpty()) {
      out.append(bytes.toByteArray().decodeToString())
      bytes.clear()
    }
  }
  var i = 0
  while (i < text.length) {
    val c = text[i]
    val high = if (c == '%') hexValue(text.getOrNull(i + 1)) else -1
    val low = if (high >= 0) hexValue(text.getOrNull(i + 2)) else -1
    if (high >= 0 && low >= 0) {
      bytes.add((high * 16 + low).toByte())
      i += 3
    } else {
      flushBytes()
      out.append(c)
      i++
    }
  }
  flushBytes()
  return out.toString()
}

private fun hexValue(c: Char?): Int = when (c) {
  null -> -1
  in '0'..'9' -> c - '0'
  in 'a'..'f' -> c - 'a' + 10
  in 'A'..'F' -> c - 'A' + 10
  else -> -1
}
