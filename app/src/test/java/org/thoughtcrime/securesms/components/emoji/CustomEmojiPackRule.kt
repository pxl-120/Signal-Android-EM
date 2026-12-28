/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.emoji

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.rules.ExternalResource
import org.signal.emoji.EmojiDependencies
import org.thoughtcrime.securesms.dependencies.EmojiDependenciesProvider
import java.io.File

/**
 * Installs an imported custom emoji pack for the length of a test: `:pepega:` (square, with the alias `pepe` and the
 * literal `o7`), `:wide:` (three times as wide as it's tall), `:remote:`, which lives on a server, and [LONG_TOKEN], which
 * has the alias `long`.
 */
class CustomEmojiPackRule : ExternalResource() {

  companion object {
    /** 62 bytes. */
    val LONG_TOKEN = ":${"x".repeat(60)}:"
  }

  private val application: Application
    get() = ApplicationProvider.getApplicationContext()

  private val packDirectory: File
    get() = File(application.filesDir, "custom_emoji/current")

  override fun before() {
    val media = File(packDirectory, "media").apply { mkdirs() }
    writePng(File(media, "pepega.png"), width = 32, height = 32, color = Color.GREEN)
    writePng(File(media, "wide.png"), width = 96, height = 32, color = Color.BLUE)

    File(packDirectory, "emoji.json").writeText(
      """
      {
        "emoji": [
          { "token": "pepega", "file": "pepega.png", "aliases": ["pepe"], "literals": ["o7"] },
          { "token": "wide", "file": "wide.png" },
          { "token": "remote", "url": "https://example.org/remote.webp" },
          { "token": "${LONG_TOKEN.trim(':')}", "file": "pepega.png", "aliases": ["long"] }
        ]
      }
      """.trimIndent()
    )

    // Another test in this process may have swapped the provider for one without custom emoji.
    EmojiDependencies.testInject(application, EmojiDependenciesProvider)
    InlineMediaProvider.clearCache()
    CustomEmojiRegistry.reload()

    // Loaded right away, since AppDependencies may still hold an earlier test's application, whose files are gone.
    check(CustomEmojiRegistry.isCustomToken(application, ":pepega:")) { "The pack didn't load" }
  }

  override fun after() {
    packDirectory.deleteRecursively()
    InlineMediaProvider.clearCache()
    CustomEmojiRegistry.reload()
  }

  private fun writePng(file: File, width: Int, height: Int, color: Int) {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
  }
}
