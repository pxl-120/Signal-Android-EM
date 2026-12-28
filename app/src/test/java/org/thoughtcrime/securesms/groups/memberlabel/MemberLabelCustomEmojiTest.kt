/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.groups.memberlabel

import android.app.Application
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.mockk.every
import io.mockk.mockkObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.signal.emoji.EmojiSource
import org.thoughtcrime.securesms.components.emoji.CustomEmojiPackRule
import org.thoughtcrime.securesms.testutil.MockAppDependenciesRule
import org.thoughtcrime.securesms.testutil.MockSignalStoreRule

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MemberLabelCustomEmojiTest {

  @get:Rule
  val appDependencies = MockAppDependenciesRule()

  @get:Rule
  val signalStore = MockSignalStoreRule()

  @get:Rule
  val pack = CustomEmojiPackRule()

  @Test
  fun `a custom emoji can be a label's emoji`() = withEmojiSource {
    assertThat(MemberLabel.sanitizeEmoji(":pepega:")).isEqualTo(":pepega:")
  }

  @Test
  fun `a token that isn't in the pack cannot`() = withEmojiSource {
    assertThat(MemberLabel.sanitizeEmoji(":nobody:")).isNull()
    assertThat(MemberLabel.sanitizeEmoji("pepega")).isNull()
  }

  @Test
  fun `neither can several tokens, or a token with text`() = withEmojiSource {
    assertThat(MemberLabel.sanitizeEmoji(":pepega::wide:")).isNull()
    assertThat(MemberLabel.sanitizeEmoji(":pepega: hi")).isNull()
  }

  @Test
  fun `a token over the byte limit is dropped rather than cut short`() = withEmojiSource {
    assertThat(MemberLabel.sanitizeEmoji(":${"x".repeat(60)}:")).isNull()
  }

  @Test
  fun `a label's emoji can be as long as the server accepts`() {
    assertThat(MemberLabelLimits.isEmojiTooLong(":${"x".repeat(29)}:")).isFalse()
    assertThat(MemberLabelLimits.isEmojiTooLong(":${"x".repeat(30)}:")).isTrue()
    assertThat(MemberLabelLimits.isEmojiTooLong("\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67\u200D\uD83D\uDC66")).isFalse() // A family, 25 bytes
    assertThat(MemberLabelLimits.isEmojiTooLong("\uD83D\uDC69\uD83C\uDFFB\u200D\u2764\uFE0F\u200D\uD83D\uDC8B\u200D\uD83D\uDC68\uD83C\uDFFC")).isTrue() // A kiss with two skin tones, 35 bytes
  }

  @Test
  fun `a custom emoji counts as one character`() {
    assertThat(MemberLabel.sanitizeLabelText(":pepega:".repeat(25))).isEqualTo(":pepega:".repeat(24))
    assertThat(MemberLabel.sanitizeLabelText("Head of :pepega: affairs:wide: and more")).isEqualTo("Head of :pepega: affairs:wide: and m")
    assertThat(MemberLabelLimits.remainingCharacters("hi :pepega:")).isEqualTo(20)
  }

  @Test
  fun `one that may not load still does`() {
    assertThat(MemberLabel.sanitizeLabelText(":remote:".repeat(25))).isEqualTo(":remote:".repeat(24))
  }

  @Test
  fun `a name that isn't in the pack counts in full`() {
    assertThat(MemberLabelLimits.remainingCharacters(":nobody:")).isEqualTo(16)
    assertThat(MemberLabel.sanitizeLabelText(":nobody:".repeat(4))).isEqualTo(":nobody:".repeat(3))
  }

  @Test
  fun `a custom emoji that doesn't fit is dropped as a whole`() {
    assertThat(MemberLabel.sanitizeLabelText("a".repeat(24) + ":pepega:")).isEqualTo("a".repeat(24))
    assertThat(MemberLabel.sanitizeLabelText(CustomEmojiPackRule.LONG_TOKEN.repeat(8))).isEqualTo(CustomEmojiPackRule.LONG_TOKEN.repeat(7))
  }

  @Test
  fun `names don't use up the bytes meant for text`() {
    val text = "\uD83C\uDF89".repeat(12)
    assertThat(MemberLabel.sanitizeLabelText(":pepega:".repeat(12) + text)).isEqualTo(":pepega:".repeat(12) + text)
  }

  @Test
  fun `only a label within its limits can be saved`() {
    assertThat(MemberLabelUiState(labelText = ":pepega:".repeat(24), hasChanges = true).isSaveEnabled).isTrue()

    val unfinished = MemberLabelUiState(labelText = ":pepega:".repeat(23) + ":pepeg", hasChanges = true)
    assertThat(unfinished.isSaveEnabled).isFalse()
    assertThat(unfinished.remainingCharacters).isEqualTo(-5)
  }

  @Test
  fun `only the name of a custom emoji may go over the limit while typing`() {
    val full = "a".repeat(23)
    listOf(":pepeg", ":pepe:", ":wid").forEach { assertThat(MemberLabelLimits.truncateWhileTyping(full + it)).isEqualTo(full + it) }
    listOf(":nobody", ":pepegaz", "pepega").forEach { assertThat(MemberLabelLimits.truncateWhileTyping(full + it)).isEqualTo((full + it).take(24)) }
    assertThat(MemberLabelLimits.truncateWhileTyping("a$full:pepeg")).isEqualTo("a$full")
  }

  private fun withEmojiSource(block: () -> Unit) {
    val source = EmojiSource.loadAssetBasedEmojis()
    mockkObject(EmojiSource) {
      every { EmojiSource.latest } returns source
      block()
    }
  }
}
