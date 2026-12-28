/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.groups.memberlabel

import androidx.annotation.ColorInt
import org.signal.core.util.BidiUtil
import org.signal.core.util.StringUtil
import org.signal.emoji.EmojiUtil
import org.signal.emoji.isCustomEmoji
import org.thoughtcrime.securesms.conversation.colors.NameColor
import org.thoughtcrime.securesms.recipients.Recipient

/**
 * A member's custom label within a group.
 */
data class MemberLabel(
  val emoji: String?,
  val text: String
) {

  /**
   * The label text formatted for display.
   *
   * Use this in all rendering contexts. Use [text] only when comparing or persisting values.
   */
  val displayText: String get() = BidiUtil.isolateBidi(text)

  companion object {
    const val MIN_LABEL_GRAPHEMES = 1
    const val MAX_LABEL_GRAPHEMES = 24
    const val MAX_LABEL_BYTES = 96
    const val MAX_EMOJI_BYTES = 48

    /**
     * Truncates label [text] to the grapheme and byte limits without any whitespace normalization.
     * A custom emoji counts as one grapheme, see [MemberLabelLimits].
     */
    @JvmStatic
    fun truncateLabelText(text: String): String = MemberLabelLimits.truncate(text)

    /**
     * Sanitizes and truncates label [text].
     */
    @JvmStatic
    fun sanitizeLabelText(text: String): String = truncateLabelText(normalizeLabelText(text))

    /** [sanitizeLabelText] without the truncation. */
    fun normalizeLabelText(text: String): String = StringUtil.trimToVisualBounds(text.replace(Regex("\\s+"), " "))

    /**
     * Returns [emoji] if it is a single valid emoji, or a custom emoji `:token:`, within [MAX_EMOJI_BYTES], otherwise null.
     */
    @JvmStatic
    fun sanitizeEmoji(emoji: String?): String? {
      val trimmed = StringUtil.trimToFit(emoji, MAX_EMOJI_BYTES)
      return trimmed.takeIf { it.isNotBlank() && (EmojiUtil.isEmoji(it) || isCustomEmoji(it)) }
    }
  }
}

data class StyledMemberLabel(
  val label: MemberLabel,
  @param:ColorInt val tintColor: Int
)

data class GroupMemberWithLabel(
  val recipient: Recipient,
  val isAdmin: Boolean,
  val label: MemberLabel,
  val nameColor: NameColor
)
