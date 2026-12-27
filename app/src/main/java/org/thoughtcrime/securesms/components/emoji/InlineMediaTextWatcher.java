package org.thoughtcrime.securesms.components.emoji;

import android.content.Context;
import android.text.Editable;
import android.text.Selection;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.function.Predicate;

/**
 * Live custom emoji in an editable field: swaps each completed {@code :alias:} or literal for its
 * {@code :token:}, and draws tokens (and inline media URLs) as they're typed. Used by the message compose
 * field and the group member label field.
 */
public final class InlineMediaTextWatcher implements TextWatcher {

  private final EditText                editText;
  private final Predicate<CharSequence> swapFilter;

  private boolean changeInProgress = false;

  private InlineMediaTextWatcher(@NonNull EditText editText, @NonNull Predicate<CharSequence> swapFilter) {
    this.editText   = editText;
    this.swapFilter = swapFilter;
  }

  public static void attach(@NonNull EditText editText) {
    attach(editText, text -> true);
  }

  /**
   * @param swapFilter Whether the field can hold the text that swapping in tokens would produce. A token can be longer
   *                   than what was typed, and a field with a length limit would otherwise cut it in half.
   */
  public static void attach(@NonNull EditText editText, @NonNull Predicate<CharSequence> swapFilter) {
    // The deleter comes first so that a chip is gone before the text is drawn again.
    editText.addTextChangedListener(new InlineMediaDeleter());
    editText.addTextChangedListener(new InlineMediaTextWatcher(editText, swapFilter));
  }

  @Override
  public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

  @Override
  public void onTextChanged(CharSequence s, int start, int before, int count) {}

  @Override
  public void afterTextChanged(@Nullable Editable s) {
    if (changeInProgress || s == null) {
      return;
    }

    changeInProgress = true;
    try {
      swapCompletedNames(s);

      int selectionStart = editText.getSelectionStart();
      int selectionEnd   = editText.getSelectionEnd();

      SpannableStringBuilder updated = InlineMediaProvider.inlinify(s, editText);
      if (!sameTextAndInlineSpans(s, updated)) {
        s.replace(0, s.length(), updated);
        int newLen = s.length();
        Selection.setSelection(
            s,
            Math.max(0, Math.min(selectionStart, newLen)),
            Math.max(0, Math.min(selectionEnd, newLen))
        );
      }
    } finally {
      changeInProgress = false;
    }
  }

  private void swapCompletedNames(@NonNull Editable s) {
    Context context = editText.getContext();

    SpannableStringBuilder swapped = new SpannableStringBuilder(s.toString());
    boolean                changed = CustomEmojiAliasResolver.swapCompletedAliases(swapped, context);
    changed |= CustomEmojiLiteralResolver.swapCompletedLiterals(swapped, context);

    if (changed && swapFilter.test(swapped)) {
      CustomEmojiAliasResolver.swapCompletedAliases(s, context);
      CustomEmojiLiteralResolver.swapCompletedLiterals(s, context);
    }
  }

  private static boolean sameTextAndInlineSpans(@NonNull Editable current, @NonNull SpannableStringBuilder updated) {
    if (!current.toString().contentEquals(updated)) {
      return false;
    }

    InlineMediaSpan[] currentSpans = current.getSpans(0, current.length(), InlineMediaSpan.class);
    InlineMediaSpan[] updatedSpans = updated.getSpans(0, updated.length(), InlineMediaSpan.class);

    if (currentSpans.length != updatedSpans.length) {
      return false;
    }

    for (int i = 0; i < currentSpans.length; i++) {
      int cs = current.getSpanStart(currentSpans[i]);
      int ce = current.getSpanEnd(currentSpans[i]);
      int us = updated.getSpanStart(updatedSpans[i]);
      int ue = updated.getSpanEnd(updatedSpans[i]);

      if (cs != us || ce != ue) {
        return false;
      }
    }

    return true;
  }
}
