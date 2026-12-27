/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.settings.app.appearance

import android.net.Uri
import androidx.annotation.WorkerThread
import org.signal.appsettings.appearance.SignalPlusSettingsState
import org.thoughtcrime.securesms.components.emoji.CustomEmojiPackManager
import org.thoughtcrime.securesms.components.emoji.CustomEmojiPackUpdater
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore

/**
 * The storage access behind the "Signal+ settings" section of [AppearanceSettingsViewModel].
 */
object SignalPlusSettingsRepository {

  fun getState(): SignalPlusSettingsState {
    val settings = SignalStore.settings
    return SignalPlusSettingsState(
      inlineUrlMediaEnabled = settings.isInlineUrlMediaEnabled,
      customEmojiSearchFirst = settings.isCustomEmojiSearchFirst,
      customEmojiNamesAsLiterals = settings.isCustomEmojiNamesAsLiterals,
      customEmojiImportFromUrl = settings.isCustomEmojiImportFromUrl,
      customEmojiPackZipUrl = settings.customEmojiPackZipUrl,
      customEmojiPackVersionUrl = settings.customEmojiPackVersionUrl,
      customEmojiPackVersion = settings.customEmojiPackVersion,
      customEmojiPackLastCheck = settings.customEmojiPackLastCheck,
      customEmojiPackLastUpdate = settings.customEmojiPackLastUpdate
    )
  }

  fun setInlineUrlMediaEnabled(enabled: Boolean) {
    SignalStore.settings.isInlineUrlMediaEnabled = enabled
  }

  fun setCustomEmojiSearchFirst(enabled: Boolean) {
    SignalStore.settings.isCustomEmojiSearchFirst = enabled
  }

  fun setCustomEmojiNamesAsLiterals(enabled: Boolean) {
    SignalStore.settings.isCustomEmojiNamesAsLiterals = enabled
  }

  fun setCustomEmojiImportFromUrl(enabled: Boolean) {
    SignalStore.settings.isCustomEmojiImportFromUrl = enabled
  }

  /** Imports the pack at [uri], throwing if it's invalid. */
  @WorkerThread
  fun importLocalPack(uri: Uri) {
    CustomEmojiPackManager.importZip(AppDependencies.application, uri)
  }

  /** Downloads and imports the pack at [zipUrl], throwing if that fails. */
  @WorkerThread
  fun importUrlPack(zipUrl: String, versionUrl: String) {
    CustomEmojiPackUpdater.applyFromUrl(AppDependencies.application, zipUrl, versionUrl)
  }
}
