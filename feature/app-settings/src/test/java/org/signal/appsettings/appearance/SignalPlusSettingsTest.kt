/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.appsettings.appearance

import android.app.Application
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SignalPlusSettingsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private val events = mutableListOf<AppearanceSettingsEvent>()

  @Test
  fun `the toggles emit their events`() {
    setContent(SignalPlusSettingsState(customEmojiSearchFirst = true))

    click(SignalPlusSettingsTestTags.ROW_INLINE_URL_MEDIA)
    click(SignalPlusSettingsTestTags.ROW_SEARCH_FIRST)
    click(SignalPlusSettingsTestTags.ROW_NAMES_AS_LITERALS)

    assertThat(events).isEqualTo(
      listOf<AppearanceSettingsEvent>(
        SignalPlusSettingsEvent.InlineUrlMediaToggled(true),
        SignalPlusSettingsEvent.CustomEmojiSearchFirstToggled(false),
        SignalPlusSettingsEvent.CustomEmojiNamesAsLiteralsToggled(true)
      )
    )
  }

  @Test
  fun `a local pack is imported from a file`() {
    setContent(SignalPlusSettingsState(customEmojiImportFromUrl = false))

    click(SignalPlusSettingsTestTags.ROW_IMPORT_LOCAL_PACK)

    assertThat(events).contains(SignalPlusSettingsEvent.ImportLocalPackClicked)
    composeTestRule.onNodeWithTag(SignalPlusSettingsTestTags.ROW_DOWNLOAD_AND_APPLY).assertDoesNotExist()
  }

  @Test
  fun `a remote pack is applied with its saved URLs`() {
    setContent(
      SignalPlusSettingsState(
        customEmojiImportFromUrl = true,
        customEmojiPackZipUrl = "https://example.org/pack.zip",
        customEmojiPackVersionUrl = "https://example.org/version",
        customEmojiPackVersion = "42"
      )
    )

    scrollTo(SignalPlusSettingsTestTags.ROW_DOWNLOAD_AND_APPLY)
    composeTestRule.onNodeWithText("Current version: 42").assertExists()
    click(SignalPlusSettingsTestTags.ROW_DOWNLOAD_AND_APPLY)

    val event = events.single() as SignalPlusSettingsEvent.UrlPackApplied
    assertThat(event.zipUrl).isEqualTo("https://example.org/pack.zip")
    assertThat(event.versionUrl).isEqualTo("https://example.org/version")
  }

  private fun setContent(state: SignalPlusSettingsState) {
    composeTestRule.setContent {
      AppearanceSettingsScreen(state = AppearanceSettingsState(signalPlus = state), onEvent = { events += it })
    }
  }

  private fun click(tag: String) {
    scrollTo(tag)
    composeTestRule.onNodeWithTag(tag).performClick()
  }

  private fun scrollTo(tag: String) {
    composeTestRule.onNodeWithTag(AppearanceSettingsTestTags.SCROLLER).performScrollToNode(hasTestTag(tag))
  }
}
