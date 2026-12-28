/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.emoji

import android.app.Application
import android.widget.EditText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import io.mockk.every
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.signal.emoji.Emojifier
import org.thoughtcrime.securesms.groups.memberlabel.MemberLabelLimits
import org.thoughtcrime.securesms.testutil.MockAppDependenciesRule
import org.thoughtcrime.securesms.testutil.MockSignalStoreRule

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CustomInlineMediaTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @get:Rule
  val appDependencies = MockAppDependenciesRule()

  @get:Rule
  val signalStore = MockSignalStoreRule()

  @get:Rule
  val pack = CustomEmojiPackRule()

  @Before
  fun setUp() {
    every { signalStore.settings.isPreferSystemEmoji } returns true
    every { signalStore.settings.isIncognitoKeyboardEnabled } returns false
    every { signalStore.settings.isInlineUrlMediaEnabled } returns false
    every { signalStore.settings.isCustomEmojiNamesAsLiterals } returns false
  }

  @Test
  fun `Compose text draws a token over its own characters`() {
    val (text, content) = emojify("hi :pepega: there")

    assertThat(text.text).isEqualTo("hi :pepega: there")
    assertThat(text.placeholders()).containsExactly(3 to 11)
    assertThat(content.keys).hasSize(1)
  }

  @Test
  fun `Compose text leaves unknown tokens alone`() {
    val (text, content) = emojify("hi :nobody: there")

    assertThat(text.text).isEqualTo("hi :nobody: there")
    assertThat(content.keys).isEmpty()
  }

  @Test
  fun `Compose text makes room for a wide emote once it has loaded`() {
    lateinit var content: Map<String, InlineTextContent>
    composeTestRule.setContent {
      Emojifier(text = ":wide:", fontSize = 10.sp) { _, inlineContent -> content = inlineContent }
    }

    composeTestRule.waitUntil(5_000) { content.values.single().placeholder.run { width.value > height.value * 2.9f } }
    assertThat(content.values.single().placeholder.height.value).isGreaterThan(10f)
  }

  @Test
  fun `an editable field draws tokens and swaps in completed aliases and literals`() {
    val field = field()

    field.type(":pepe:")
    assertThat(field.text.toString()).isEqualTo(":pepega:")
    assertThat(field.mediaSpans()).hasSize(1)

    field.type(" o7 ")
    assertThat(field.text.toString()).isEqualTo(":pepega: :pepega:")
    assertThat(field.mediaSpans()).hasSize(2)
  }

  @Test
  fun `a label field keeps an alias whose token would not fit`() {
    val field = field()
    field.setText(CustomEmojiPackRule.LONG_TOKEN.repeat(7))

    field.type(":long:")

    assertThat(field.text.toString()).isEqualTo(CustomEmojiPackRule.LONG_TOKEN.repeat(7) + ":long:")
    assertThat(field.mediaSpans()).hasSize(7)
  }

  private fun emojify(text: String): Pair<AnnotatedString, Map<String, InlineTextContent>> {
    lateinit var result: Pair<AnnotatedString, Map<String, InlineTextContent>>
    composeTestRule.setContent {
      Emojifier(text = text, fontSize = 14.sp) { annotatedText, inlineContent -> result = annotatedText to inlineContent }
    }
    composeTestRule.waitForIdle()
    return result
  }

  private fun AnnotatedString.placeholders(): List<Pair<Int, Int>> {
    return getStringAnnotations(0, length).filter { it.item.startsWith("inline-media") }.map { it.start to it.end }
  }

  private fun field(): EditText {
    return EditText(ApplicationProvider.getApplicationContext()).also { InlineMediaTextWatcher.attach(it, MemberLabelLimits::fits) }
  }

  private fun EditText.type(characters: String) = characters.forEach { text.append(it) }

  private fun EditText.mediaSpans(): List<InlineMediaSpan> = text.getSpans(0, text.length, InlineMediaSpan::class.java).toList()
}
