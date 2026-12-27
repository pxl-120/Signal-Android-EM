/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.groups.memberlabel

import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isLessThanOrEqualTo
import io.mockk.every
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.thoughtcrime.securesms.components.emoji.CustomEmojiPackRule
import org.thoughtcrime.securesms.components.emoji.InlineMediaSpan
import org.thoughtcrime.securesms.testutil.MockAppDependenciesRule
import org.thoughtcrime.securesms.testutil.MockSignalStoreRule

/** Types into the label field the way [MemberLabelViewModel] hosts it, which cuts the text to the label's limits. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MemberLabelTextFieldTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @get:Rule
  val appDependencies = MockAppDependenciesRule()

  @get:Rule
  val signalStore = MockSignalStoreRule()

  @get:Rule
  val pack = CustomEmojiPackRule()

  private var label by mutableStateOf("")

  @Before
  fun setUp() {
    every { signalStore.settings.isPreferSystemEmoji } returns true
    every { signalStore.settings.isIncognitoKeyboardEnabled } returns false
    every { signalStore.settings.isCustomEmojiNamesAsLiterals } returns false

    composeTestRule.setContent {
      MemberLabelTextField(
        value = label,
        onValueChange = { label = MemberLabel.truncateLabelText(it) },
        remainingCharacters = 24,
        hasClearableContent = false,
        onClear = {},
        onDone = {},
        focusRequester = remember { FocusRequester() },
        leadingIcon = {}
      )
    }
  }

  @Test
  fun `a typed token is drawn, and kept as text in the label`() {
    type("hi :pepega: yo")

    assertThat(label).isEqualTo("hi :pepega: yo")
    assertThat(emoteCount()).isEqualTo(1)
  }

  @Test
  fun `a completed alias becomes its token in the label`() {
    type("hi :pepe:")

    assertThat(label).isEqualTo("hi :pepega:")
    assertThat(emoteCount()).isEqualTo(1)
  }

  @Test
  fun `the label stops at its limit`() {
    type(":pepega: and then much too much text")

    assertThat(label).isEqualTo(":pepega: and then much t")
    assertThat(editText().text.toString()).isEqualTo(label)
    assertThat(emoteCount()).isEqualTo(1)
  }

  @Test
  fun `the label stops at its byte limit`() {
    // Eleven bytes each, so the bytes run out well before the characters do.
    repeat(12) { insert("\uD83D\uDC69\u200D\uD83D\uDCBB") }

    assertThat(editText().text.toString()).isEqualTo(label)
    assertThat(label.toByteArray().size).isLessThanOrEqualTo(MemberLabel.MAX_LABEL_BYTES)
    assertThat(label.length).isGreaterThan(0)
  }

  private fun type(characters: String) {
    characters.forEach { insert(it.toString()) }
  }

  private fun insert(characters: String) {
    composeTestRule.runOnUiThread { editText().run { text.insert(length(), characters) } }
    composeTestRule.waitForIdle()
  }

  private fun emoteCount(): Int = editText().text.run { getSpans(0, length, InlineMediaSpan::class.java).size }

  private fun editText(): EditText = checkNotNull(composeTestRule.activity.window.decorView.findEditText())

  private fun View.findEditText(): EditText? {
    return this as? EditText ?: (this as? ViewGroup)?.let { group -> (0 until group.childCount).firstNotNullOfOrNull { group.getChildAt(it).findEditText() } }
  }
}
