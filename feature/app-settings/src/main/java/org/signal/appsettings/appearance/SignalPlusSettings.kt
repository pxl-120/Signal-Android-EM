/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.appsettings.appearance

import android.net.Uri
import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.signal.appsettings.R
import org.signal.core.ui.compose.Dividers
import org.signal.core.ui.compose.Rows
import org.signal.core.ui.compose.TextFields
import org.signal.core.ui.compose.Texts
import java.text.DateFormat
import java.util.Date

/** The state of the "Signal+ settings" section at the bottom of [AppearanceSettingsScreen]. */
data class SignalPlusSettingsState(
  val inlineUrlMediaEnabled: Boolean = false,
  val customEmojiSearchFirst: Boolean = false,
  val customEmojiNamesAsLiterals: Boolean = false,
  val customEmojiImportFromUrl: Boolean = false,
  val customEmojiPackZipUrl: String = "",
  val customEmojiPackVersionUrl: String = "",
  val customEmojiPackVersion: String = "",
  val customEmojiPackLastCheck: Long = 0L,
  val customEmojiPackLastUpdate: Long = 0L
)

/** Everything the user can do in the "Signal+ settings" section. */
sealed interface SignalPlusSettingsEvent : AppearanceSettingsEvent {

  data class InlineUrlMediaToggled(val enabled: Boolean) : SignalPlusSettingsEvent

  data class CustomEmojiSearchFirstToggled(val enabled: Boolean) : SignalPlusSettingsEvent

  data class CustomEmojiNamesAsLiteralsToggled(val enabled: Boolean) : SignalPlusSettingsEvent

  /** The user chose where custom emote packs come from: a local file, or a URL. */
  data class ImportMethodSelected(val fromUrl: Boolean) : SignalPlusSettingsEvent

  /** The user tapped the row that imports a pack from a local file, which asks them to pick one first. */
  data object ImportLocalPackClicked : SignalPlusSettingsEvent

  /** The user picked a local pack to import. */
  class LocalPackPicked(val uri: Uri) : SignalPlusSettingsEvent

  /** The user asked to download the pack at [zipUrl]. Not a data class, so that the URLs stay out of the logs. */
  class UrlPackApplied(val zipUrl: String, val versionUrl: String) : SignalPlusSettingsEvent
}

/** The one-shot effects of the "Signal+ settings" section that need an Activity. */
sealed interface SignalPlusSettingsAction : AppearanceSettingsAction {

  /** Opens the system's document picker for a pack `.zip`. */
  data object PickLocalPack : SignalPlusSettingsAction

  /** Shows a toast. [detail] fills in the message's argument, if it has one. Not a data class, since it may hold a URL. */
  class ShowToast(@param:StringRes val message: Int, val detail: String? = null) : SignalPlusSettingsAction
}

@VisibleForTesting
object SignalPlusSettingsTestTags {
  const val ROW_INLINE_URL_MEDIA = "row-signal-plus-inline-url-media"
  const val ROW_SEARCH_FIRST = "row-signal-plus-search-first"
  const val ROW_NAMES_AS_LITERALS = "row-signal-plus-names-as-literals"
  const val ROW_PACK_SOURCE = "row-signal-plus-pack-source"
  const val ROW_IMPORT_LOCAL_PACK = "row-signal-plus-import-local-pack"
  const val ROW_DOWNLOAD_AND_APPLY = "row-signal-plus-download-and-apply"
}

private const val SOURCE_LOCAL = "local"
private const val SOURCE_URL = "url"

/** The "Signal+ settings" section: inline media privacy, custom emoji behavior, and importing a custom emote pack. */
internal fun LazyListScope.signalPlusSettings(
  state: SignalPlusSettingsState,
  onEvent: (SignalPlusSettingsEvent) -> Unit
) {
  item {
    Dividers.Default()
  }

  item {
    Texts.SectionHeader(text = stringResource(R.string.appearance_settings__signal_plus_section))
  }

  item {
    Rows.ToggleRow(
      checked = state.inlineUrlMediaEnabled,
      text = stringResource(R.string.appearance_settings__render_inline_url_media),
      label = stringResource(R.string.appearance_settings__render_inline_url_media_warning),
      onCheckChanged = { onEvent(SignalPlusSettingsEvent.InlineUrlMediaToggled(it)) },
      modifier = Modifier.testTag(SignalPlusSettingsTestTags.ROW_INLINE_URL_MEDIA)
    )
  }

  item {
    Rows.ToggleRow(
      checked = state.customEmojiSearchFirst,
      text = stringResource(R.string.appearance_settings__show_custom_emoji_first),
      label = stringResource(R.string.appearance_settings__show_custom_emoji_first_label),
      onCheckChanged = { onEvent(SignalPlusSettingsEvent.CustomEmojiSearchFirstToggled(it)) },
      modifier = Modifier.testTag(SignalPlusSettingsTestTags.ROW_SEARCH_FIRST)
    )
  }

  item {
    Rows.ToggleRow(
      checked = state.customEmojiNamesAsLiterals,
      text = stringResource(R.string.appearance_settings__custom_emoji_names_as_literals),
      label = stringResource(R.string.appearance_settings__custom_emoji_names_as_literals_label),
      onCheckChanged = { onEvent(SignalPlusSettingsEvent.CustomEmojiNamesAsLiteralsToggled(it)) },
      modifier = Modifier.testTag(SignalPlusSettingsTestTags.ROW_NAMES_AS_LITERALS)
    )
  }

  item {
    Rows.RadioListRow(
      text = stringResource(R.string.appearance_settings__custom_emote_pack_source),
      labels = arrayOf(
        stringResource(R.string.appearance_settings__import_from_local_file),
        stringResource(R.string.appearance_settings__import_from_url)
      ),
      values = arrayOf(SOURCE_LOCAL, SOURCE_URL),
      selectedValue = if (state.customEmojiImportFromUrl) SOURCE_URL else SOURCE_LOCAL,
      onSelected = { onEvent(SignalPlusSettingsEvent.ImportMethodSelected(fromUrl = it == SOURCE_URL)) },
      modifier = Modifier.testTag(SignalPlusSettingsTestTags.ROW_PACK_SOURCE)
    )
  }

  if (state.customEmojiImportFromUrl) {
    // One item, so that what's typed isn't lost when a field scrolls out of the list.
    item {
      UrlPackSource(state = state, onEvent = onEvent)
    }
  } else {
    item {
      Rows.TextRow(
        text = stringResource(R.string.appearance_settings__import_custom_emote_pack),
        onClick = { onEvent(SignalPlusSettingsEvent.ImportLocalPackClicked) },
        modifier = Modifier.testTag(SignalPlusSettingsTestTags.ROW_IMPORT_LOCAL_PACK)
      )
    }
  }
}

@Composable
private fun UrlPackSource(
  state: SignalPlusSettingsState,
  onEvent: (SignalPlusSettingsEvent) -> Unit
) {
  var zipUrl by remember(state.customEmojiPackZipUrl) { mutableStateOf(state.customEmojiPackZipUrl) }
  var versionUrl by remember(state.customEmojiPackVersionUrl) { mutableStateOf(state.customEmojiPackVersionUrl) }

  Column {
    TextFields.TextField(
      value = zipUrl,
      onValueChange = { zipUrl = it },
      label = { Text(stringResource(R.string.appearance_settings__pack_zip_url)) },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 4.dp)
    )

    TextFields.TextField(
      value = versionUrl,
      onValueChange = { versionUrl = it },
      label = { Text(stringResource(R.string.appearance_settings__pack_version_url)) },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 4.dp)
    )

    Rows.TextRow(
      text = stringResource(R.string.appearance_settings__download_and_apply),
      onClick = { onEvent(SignalPlusSettingsEvent.UrlPackApplied(zipUrl.trim(), versionUrl.trim())) },
      modifier = Modifier.testTag(SignalPlusSettingsTestTags.ROW_DOWNLOAD_AND_APPLY)
    )

    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
      Text(stringResource(R.string.appearance_settings__current_version, state.customEmojiPackVersion.ifEmpty { "—" }))
      Text(stringResource(R.string.appearance_settings__last_version_check, formatTimestamp(state.customEmojiPackLastCheck)))
      Text(stringResource(R.string.appearance_settings__last_update, formatTimestamp(state.customEmojiPackLastUpdate)))
    }
  }
}

private fun formatTimestamp(timestamp: Long): String {
  return if (timestamp <= 0L) {
    "—"
  } else {
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestamp))
  }
}
