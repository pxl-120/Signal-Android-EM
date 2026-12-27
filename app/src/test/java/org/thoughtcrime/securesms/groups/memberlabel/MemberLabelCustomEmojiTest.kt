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

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MemberLabelCustomEmojiTest {

  @get:Rule
  val appDependencies = MockAppDependenciesRule()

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
  fun `fitsLabelLimits follows the character limit`() {
    assertThat(MemberLabel.fitsLabelLimits("a".repeat(MemberLabel.MAX_LABEL_GRAPHEMES))).isTrue()
    assertThat(MemberLabel.fitsLabelLimits("a".repeat(MemberLabel.MAX_LABEL_GRAPHEMES + 1))).isFalse()
  }

  private fun withEmojiSource(block: () -> Unit) {
    val source = EmojiSource.loadAssetBasedEmojis()
    mockkObject(EmojiSource) {
      every { EmojiSource.latest } returns source
      block()
    }
  }
}
