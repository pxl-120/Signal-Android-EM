/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.groups.memberlabel

import org.signal.core.util.BreakIteratorCompat
import org.signal.core.util.utf8Size
import org.thoughtcrime.securesms.components.emoji.CustomEmojiRegistry
import org.thoughtcrime.securesms.components.emoji.CustomInlineMediaSource
import org.thoughtcrime.securesms.dependencies.AppDependencies

/**
 * How much fits in a member label. Signal's own limits apply to its text, but a custom emoji counts as a single
 * character no matter how long its name is, as long as everything together is something the server accepts.
 */
object MemberLabelLimits {

  /** What encrypting a label or its emoji adds to its size. */
  private const val ENCRYPTION_BYTES = 33

  /** The server rejects a label over 512 bytes, or a label emoji over 64, both once encrypted. */
  private const val MAX_SENT_LABEL_BYTES = 512 - ENCRYPTION_BYTES
  private const val MAX_SENT_EMOJI_BYTES = 64 - ENCRYPTION_BYTES

  /** One character as the user sees it: a grapheme, or a whole custom emoji. */
  private class Character(val text: String, val isCustomEmoji: Boolean)

  /** Whether [emoji], a custom token or not, is more than the server accepts as the emoji before a label's text. */
  fun isEmojiTooLong(emoji: String): Boolean = emoji.utf8Size() > MAX_SENT_EMOJI_BYTES

  /** As much of the start of [text] as fits in a label. Never leaves part of a custom emoji's name behind. */
  fun truncate(text: String): String = charactersOf(text).run { take(countThatFit()).joinToString("") { it.text } }

  fun fits(text: CharSequence): Boolean = truncate(text.toString()) == text.toString()

  /**
   * [truncate], for text that's still being edited. The name of a custom emoji may go over the limit while it's being
   * typed, since it only starts to count as one character once it's complete.
   */
  fun truncateWhileTyping(text: String): String {
    val truncated = truncate(text)
    return if (truncated != text && fitsOnceNameIsComplete(text)) text else truncated
  }

  /** How many more characters [text] has room for or, if negative, how many it has too many. */
  fun remainingCharacters(text: String): Int {
    val characters = charactersOf(text)
    val fitting = characters.countThatFit()

    return if (fitting < characters.size) fitting - characters.size else MemberLabel.MAX_LABEL_GRAPHEMES - characters.size
  }

  /** The longest start of [inserted] that can go between [before] and [after], for text that's still being edited. */
  fun truncateInserted(before: String, inserted: String, after: String): String {
    fun fits(candidate: String): Boolean = "$before$candidate$after".let { truncateWhileTyping(it) == it }

    if (fits(inserted)) {
      return inserted
    }

    val characters = charactersOf(truncate(inserted))
    return (characters.size downTo 1)
      .map { count -> characters.take(count).joinToString("") { it.text } }
      .firstOrNull(::fits)
      .orEmpty()
  }

  private fun fitsOnceNameIsComplete(text: String): Boolean {
    return text.indices.any { start ->
      val end = start + unfinishedNameLength(text, start)
      end > start && fitsWithOneCustomEmoji(text, start, end)
    }
  }

  /** Whether [text] would fit if everything from [start] until [end] were a single custom emoji. */
  private fun fitsWithOneCustomEmoji(text: String, start: Int, end: Int): Boolean {
    val customEmoji = Character(text.substring(start, end), isCustomEmoji = true)
    val characters = charactersOf(text.substring(0, start)) + customEmoji + charactersOf(text.substring(end))
    return characters.countThatFit() == characters.size
  }

  /** How many characters from [start] could be the beginning of a custom emoji's token or alias. */
  private fun unfinishedNameLength(text: String, start: Int): Int {
    if (text[start] != ':') {
      return 0
    }

    val application = AppDependencies.application
    val typed = text.substring(start)
    return (CustomEmojiRegistry.getTokens(application) + CustomEmojiRegistry.getAliases(application)).maxOfOrNull { it.commonPrefixWith(typed).length } ?: 0
  }

  private fun charactersOf(text: String): List<Character> {
    // Only the first half of this can fit, so there's no need to go through all of, say, a pasted document. The second
    // half is there so that a name isn't cut in two, which would turn its first part into ordinary characters.
    val candidate = text.take(MAX_SENT_LABEL_BYTES * 2)

    return buildList {
      var position = 0
      for (emoji in CustomInlineMediaSource.findCustomEmoji(candidate)) {
        addAll(graphemesOf(candidate.substring(position, emoji.start)))
        add(Character(candidate.substring(emoji.start, emoji.end), isCustomEmoji = true))
        position = emoji.end
      }
      addAll(graphemesOf(candidate.substring(position)))
    }
  }

  private fun graphemesOf(text: String): List<Character> {
    return BreakIteratorCompat.getInstance().apply { setText(text) }.map { Character(it.toString(), isCustomEmoji = false) }
  }

  private fun List<Character>.countThatFit(): Int {
    var textBytes = 0
    var totalBytes = 0

    forEachIndexed { index, character ->
      val bytes = character.text.utf8Size()
      totalBytes += bytes
      if (!character.isCustomEmoji) {
        textBytes += bytes
      }

      if (index >= MemberLabel.MAX_LABEL_GRAPHEMES || textBytes > MemberLabel.MAX_LABEL_BYTES || totalBytes > MAX_SENT_LABEL_BYTES) {
        return index
      }
    }

    return size
  }
}
