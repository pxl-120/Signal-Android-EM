/*
 * Copyright 2024 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.emoji

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.TextUnit
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import org.signal.core.ui.compose.DayNightPreviews
import org.signal.core.ui.compose.Previews
import org.signal.emoji.parsing.EmojiParser

/**
 * Applies Signal or System emoji to the given content based on user settings.
 *
 * Text is transformed and passed to content as an annotated string and inline content map.
 *
 * @param fontSize The size each inline emoji is drawn at. Should match the font size of the text the content renders.
 */
@Composable
fun Emojifier(
  text: String,
  useSystemEmoji: Boolean = LocalInspectionMode.current || EmojiDependencies.preferSystemEmoji,
  fontSize: TextUnit = LocalTextStyle.current.fontSize,
  content: @Composable (AnnotatedString, Map<String, InlineTextContent>) -> Unit = { annotatedText, inlineContent ->
    Text(
      text = annotatedText,
      inlineContent = inlineContent
    )
  }
) {
  val inlineMedia = rememberInlineMedia(text, fontSize)

  if (useSystemEmoji && inlineMedia.isEmpty()) {
    content(buildAnnotatedString { append(text) }, emptyMap())
    return
  }

  val context = LocalContext.current

  val foundEmojis: List<EmojiParser.Candidate> = remember(text, useSystemEmoji) {
    if (useSystemEmoji) emptyList() else EmojiProvider.getCandidates(text)?.list.orEmpty()
  }
  val inlineContentByEmoji: Map<String, InlineTextContent> = remember(foundEmojis, fontSize) {
    foundEmojis.associate { it.drawInfo.emoji to createInlineContent(context, it.drawInfo.emoji, fontSize) }
  }

  val annotatedString = remember(text, foundEmojis, inlineMedia.keys) { buildAnnotatedString(text, foundEmojis, inlineMedia.keys) }
  content(annotatedString, inlineContentByEmoji + inlineMedia.mapKeys { it.key.inlineContentId })
}

private fun createInlineContent(context: Context, emoji: String, fontSize: TextUnit): InlineTextContent {
  return InlineTextContent(
    placeholder = Placeholder(width = fontSize, height = fontSize, PlaceholderVerticalAlign.TextCenter)
  ) {
    Image(
      painter = rememberDrawablePainter(EmojiProvider.getEmojiDrawable(context, emoji)),
      contentDescription = null
    )
  }
}

/**
 * Constructs an [AnnotatedString] from [text], substituting each emoji in [foundEmojis] and each piece of [inlineMedia]
 * with an inline content placeholder.
 *
 * An emoji collapses to a single character, which callers such as StyledText account for when they map offsets. Inline
 * media keeps its characters beneath the placeholder instead, so it shifts nothing and is still read out by its name.
 */
private fun buildAnnotatedString(
  text: String,
  foundEmojis: List<EmojiParser.Candidate>,
  inlineMedia: Set<InlineMedia>
): AnnotatedString = buildAnnotatedString {
  var nextSegmentStartIndex = 0

  val emojis = foundEmojis.map { Substitution(start = it.startIndex, end = it.endIndex, contentId = it.drawInfo.emoji, alternateText = null) }
  val media = inlineMedia
    .filter { media -> emojis.none { it.start < media.end && media.start < it.end } }
    .map { Substitution(start = it.start, end = it.end, contentId = it.inlineContentId, alternateText = text.substring(it.start, it.end)) }

  (emojis + media).sortedBy { it.start }.forEach { substitution ->
    if (substitution.start > nextSegmentStartIndex) {
      append(text, start = nextSegmentStartIndex, end = substitution.start)
    }
    if (substitution.alternateText != null) {
      appendInlineContent(substitution.contentId, substitution.alternateText)
    } else {
      appendInlineContent(substitution.contentId)
    }
    nextSegmentStartIndex = substitution.end
  }

  if (nextSegmentStartIndex < text.length) {
    append(text, start = nextSegmentStartIndex, end = text.length)
  }
}

private class Substitution(val start: Int, val end: Int, val contentId: String, val alternateText: String?)

@Composable
fun EmojiImage(
  emoji: String,
  modifier: Modifier
) {
  if (LocalInspectionMode.current) {
    Box(modifier.background(color = Color.Red, shape = CircleShape))
    return
  }

  val context = LocalContext.current
  val drawable = remember(emoji) { createCustomEmojiDrawable(context, emoji) ?: EmojiProvider.getEmojiDrawable(context, emoji) }
  val painter = rememberDrawablePainter(drawable)

  Image(
    painter = painter,
    contentDescription = emoji,
    modifier = modifier
  )
}

@Composable
@DayNightPreviews
private fun EmojifierPreview() {
  Previews.Preview {
    Emojifier(text = "This message has an emoji ❤\uFE0F")
  }
}
