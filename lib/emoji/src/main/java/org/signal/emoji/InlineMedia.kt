/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.emoji

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.google.accompanist.drawablepainter.rememberDrawablePainter

/**
 * Finds the custom emoji (`:token:`) and inline media (`:https://….gif:`) in a piece of text, so that [Emojifier] can
 * draw them the way message bubbles do. The app supplies it through [EmojiDependencies.Provider].
 */
interface InlineMediaSource {

  /** Whether [text] is exactly one custom emoji token. */
  fun isCustomEmoji(text: String): Boolean

  /** Everything in [text] to draw in place of its characters, in order and without overlaps. */
  fun find(text: String): List<InlineMedia>
}

/** One piece of inline media, standing in for the characters from [start] until [end]. */
interface InlineMedia {
  val start: Int
  val end: Int

  /** How tall to draw it, relative to the font size of the text around it. */
  val heightInEm: Float

  /**
   * A drawable about [heightPx] tall. It may still be loading, in which case it invalidates itself with its real
   * intrinsic size once it's done.
   */
  fun createDrawable(context: Context, heightPx: Int): Drawable
}

/** Used when the surrounding text doesn't say how large it is. */
private val DEFAULT_FONT_SIZE = 14.sp

/** Resolution for a custom emoji drawn on its own. The host decides how large it ends up. */
private const val CUSTOM_EMOJI_IMAGE_DP = 48

private const val INLINE_MEDIA_ID_PREFIX = "inline-media:"

internal val InlineMedia.inlineContentId: String
  get() = "$INLINE_MEDIA_ID_PREFIX$start"

/**
 * This style for text with [inlineContent] from an [Emojifier]. Inline media is taller than a line, so lines have to be
 * free to grow around it, as they do in message bubbles. With a fixed line height, it would cover the lines next to it.
 */
fun TextStyle.withRoomForInlineMedia(inlineContent: Map<String, InlineTextContent>): TextStyle {
  return if (inlineContent.keys.any { it.startsWith(INLINE_MEDIA_ID_PREFIX) }) copy(lineHeight = TextUnit.Unspecified) else this
}

/** The inline media in [text], along with the content that draws each of them. Empty when there's none, such as in previews. */
@Composable
internal fun rememberInlineMedia(text: String, fontSize: TextUnit): Map<InlineMedia, InlineTextContent> {
  val source = if (LocalInspectionMode.current) null else EmojiDependencies.inlineMediaSource
  val found = remember(text, source) { source?.find(text).orEmpty() }

  if (found.isEmpty()) {
    return emptyMap()
  }

  return found.associateWith { media ->
    key(text, media.start) {
      inlineMediaContent(media, if (fontSize.isSp) fontSize else DEFAULT_FONT_SIZE)
    }
  }
}

@Composable
private fun inlineMediaContent(media: InlineMedia, fontSize: TextUnit): InlineTextContent {
  val context = LocalContext.current
  val height = fontSize * media.heightInEm
  val heightPx = with(LocalDensity.current) { height.roundToPx() }
  val painter = rememberDrawablePainter(remember(media, heightPx) { media.createDrawable(context, heightPx) })

  // Observed, so the text makes room for the media's real aspect ratio once it has loaded.
  val intrinsicSize = painter.intrinsicSize
  val aspectRatio = if (intrinsicSize.isSpecified && intrinsicSize.width > 0f && intrinsicSize.height > 0f) {
    intrinsicSize.width / intrinsicSize.height
  } else {
    1f
  }

  return InlineTextContent(
    placeholder = Placeholder(width = height * aspectRatio, height = height, PlaceholderVerticalAlign.TextCenter)
  ) {
    Image(
      painter = painter,
      contentDescription = null,
      modifier = Modifier.fillMaxSize()
    )
  }
}

/** Whether [text] is exactly one custom emoji token, which is drawn as an image rather than as its characters. */
fun isCustomEmoji(text: String): Boolean = EmojiDependencies.inlineMediaSource?.isCustomEmoji(text) == true

/** A drawable for [emoji] if it's a custom emoji token, otherwise null. */
internal fun createCustomEmojiDrawable(context: Context, emoji: String): Drawable? {
  if (!isCustomEmoji(emoji)) {
    return null
  }

  val heightPx = (CUSTOM_EMOJI_IMAGE_DP * context.resources.displayMetrics.density).toInt()
  return EmojiDependencies.inlineMediaSource?.find(emoji)?.singleOrNull()?.createDrawable(context, heightPx)
}
