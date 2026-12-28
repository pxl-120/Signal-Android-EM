/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.emoji

import org.signal.emoji.InlineMedia
import org.signal.emoji.InlineMediaSource
import org.thoughtcrime.securesms.dependencies.AppDependencies

/**
 * Gives Compose text (anything drawn through [org.signal.emoji.Emojifier]) the same custom emoji and inline media that
 * [InlineMediaProvider.inlinify] gives a TextView, under the same privacy setting.
 */
object CustomInlineMediaSource : InlineMediaSource {

  override fun isCustomEmoji(text: String): Boolean {
    // The registry also answers to a name without its colons, which isn't a token as far as text is concerned.
    return text.startsWith(':') && text.endsWith(':') && CustomEmojiRegistry.isCustomToken(AppDependencies.application, text)
  }

  override fun find(text: String): List<InlineMedia> {
    // Tokens and inline URLs are both wrapped in colons, so most text can skip being checked against every token.
    return if (':' in text) InlineMediaProvider.findInlineMedia(AppDependencies.application, text) else emptyList()
  }

  /** Just the custom emoji out of [find], including any that aren't allowed to load. */
  fun findCustomEmoji(text: String): List<InlineMedia> = find(text).filter { isCustomEmoji(text.substring(it.start, it.end)) }
}
