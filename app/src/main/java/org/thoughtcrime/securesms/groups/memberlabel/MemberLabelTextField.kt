/*
 * Signal+ fork addition.
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.groups.memberlabel

import android.text.InputFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.signal.core.ui.compose.SignalIcons
import org.signal.emoji.EmojiTextInput
import org.signal.emoji.EmojiTextInputParams
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.components.emoji.InlineMediaTextWatcher
import org.thoughtcrime.securesms.components.emoji.SignalEmojiTextInput

private const val COUNTDOWN_DISPLAY_THRESHOLD = 9
private const val COUNTDOWN_WARN_THRESHOLD = 5

/** Stops typing at the label's limits, rather than letting [MemberLabelViewModel] cut off the end of the label. */
private val LABEL_LIMIT_FILTER = InputFilter { source, start, end, dest, destStart, destEnd ->
  val inserted = source.substring(start, end)
  val accepted = MemberLabelLimits.truncateInserted(before = dest.substring(0, destStart), inserted = inserted, after = dest.substring(destEnd))

  // Null keeps what's inserted as it is, along with its spans.
  accepted.takeIf { it != inserted }
}

/**
 * The field for editing a member label's text. Looks like [org.signal.core.ui.compose.ClearableTextField], but edits
 * with a view, since Compose text fields can't draw images. That gives it the message compose field's custom emoji:
 * tokens are drawn as they're typed, and completed aliases and literals turn into their token.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberLabelTextField(
  value: String,
  onValueChange: (String) -> Unit,
  remainingCharacters: Int,
  hasClearableContent: Boolean,
  onClear: () -> Unit,
  onDone: () -> Unit,
  focusRequester: FocusRequester,
  leadingIcon: @Composable () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val focused by interactionSource.collectIsFocusedAsState()
  val colors = TextFieldDefaults.colors(
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
  )

  val params = EmojiTextInputParams(
    value = value,
    onValueChange = onValueChange,
    enabled = true,
    singleLine = true,
    textStyle = LocalTextStyle.current.copy(color = LocalContentColor.current),
    cursorColor = LocalContentColor.current,
    capitalization = KeyboardCapitalization.Sentences,
    imeAction = ImeAction.Done,
    onImeAction = onDone,
    autofillHint = null,
    focusRequester = focusRequester,
    interactionSource = interactionSource
  )

  Column(modifier = modifier) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = TextFieldDefaults.MinHeight)
    ) {
      TextFieldDefaults.DecorationBox(
        value = value,
        innerTextField = { LabelInput(params) },
        enabled = true,
        singleLine = true,
        visualTransformation = VisualTransformation.None,
        interactionSource = interactionSource,
        placeholder = { Text(stringResource(R.string.GroupMemberLabel__label_text_placeholder)) },
        leadingIcon = leadingIcon,
        trailingIcon = { ClearButton(visible = focused && hasClearableContent, onClick = onClear) },
        colors = colors
      )
    }

    Countdown(remainingCharacters = remainingCharacters, modifier = Modifier.align(Alignment.End))
  }
}

@Composable
private fun LabelInput(params: EmojiTextInputParams) {
  if (LocalInspectionMode.current) {
    EmojiTextInput.Default.Content(params, Modifier)
  } else {
    SignalEmojiTextInput.Content(
      params = params,
      modifier = Modifier,
      onViewCreated = { view ->
        view.filters += LABEL_LIMIT_FILTER
        InlineMediaTextWatcher.attach(view, MemberLabelLimits::fits)
      }
    )
  }
}

@Composable
private fun ClearButton(visible: Boolean, onClick: () -> Unit) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(),
    exit = fadeOut()
  ) {
    IconButton(onClick = onClick) {
      Icon(
        painter = SignalIcons.X.painter,
        contentDescription = stringResource(R.string.GroupMemberLabel__accessibility_clear_label),
        tint = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}

@Composable
private fun Countdown(remainingCharacters: Int, modifier: Modifier = Modifier) {
  val alpha by animateFloatAsState(targetValue = if (remainingCharacters <= COUNTDOWN_DISPLAY_THRESHOLD) 1f else 0f, label = "countdownAlpha")

  Text(
    text = "$remainingCharacters",
    style = MaterialTheme.typography.bodySmall,
    color = if (remainingCharacters <= COUNTDOWN_WARN_THRESHOLD) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
    modifier = modifier
      .alpha(alpha)
      .padding(top = 4.dp, end = 16.dp)
  )
}
