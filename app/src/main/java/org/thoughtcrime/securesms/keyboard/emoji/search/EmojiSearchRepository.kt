package org.thoughtcrime.securesms.keyboard.emoji.search

import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import org.thoughtcrime.securesms.components.emoji.CustomEmojiRegistry
import org.thoughtcrime.securesms.database.EmojiSearchTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore

private const val MINIMUM_INLINE_QUERY_THRESHOLD = 2
private const val EMOJI_SEARCH_LIMIT = 50

private val NOT_PUNCTUATION = "[^\\p{Punct}]".toRegex()

class EmojiSearchRepository {

  private val emojiSearchTable: EmojiSearchTable = SignalDatabase.emojiSearch

  fun submitQuery(query: String, limit: Int = EMOJI_SEARCH_LIMIT): Single<List<String>> {
    val result = if (query.length >= MINIMUM_INLINE_QUERY_THRESHOLD && NOT_PUNCTUATION.matches(query.substring(query.lastIndex))) {
      Single.fromCallable { mergeCustomTokens(query, emojiSearchTable.query(query, limit), limit) }
    } else {
      Single.just(emptyList())
    }

    return result.subscribeOn(Schedulers.io())
  }

  /** Signal+: adds custom emoji matched by token, alias or literal, ordered per the "custom first" setting. */
  private fun mergeCustomTokens(query: String, standard: List<String>, limit: Int): List<String> {
    val custom = CustomEmojiRegistry.searchTokens(AppDependencies.application, query)
    val ordered = if (SignalStore.settings.isCustomEmojiSearchFirst) custom + standard else standard + custom

    return ordered.distinct().take(limit)
  }
}
