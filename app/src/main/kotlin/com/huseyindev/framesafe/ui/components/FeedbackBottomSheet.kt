package com.huseyindev.framesafe.ui.components

import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.huseyindev.framesafe.R
import com.huseyindev.framesafe.data.feedback.FeedbackCategory
import com.huseyindev.framesafe.data.feedback.FeedbackValidator
import com.huseyindev.framesafe.ui.theme.FrameSafeColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackBottomSheet(
    initialCategory: FeedbackCategory,
    contextGameTitle: String?,
    deviceSummaryLabel: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (category: FeedbackCategory, message: String) -> Unit
) {
    var selectedCategory by rememberSaveable(initialCategory) { mutableStateOf(initialCategory) }
    var messageText by rememberSaveable { mutableStateOf("") }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isSubmitting,
            dismissOnClickOutside = !isSubmitting,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !isSubmitting,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                    )
            Text(
                text = stringResource(R.string.feedback_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.feedback_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!contextGameTitle.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ui_sports_esports),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = contextGameTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            val categories = listOf(
                FeedbackCategoryOption(
                    category = FeedbackCategory.GAME_REQUEST,
                    label = stringResource(R.string.feedback_cat_game_request),
                    iconRes = R.drawable.ic_ui_sports_esports
                ),
                FeedbackCategoryOption(
                    category = FeedbackCategory.RECIPE_TUNE,
                    label = stringResource(R.string.feedback_cat_recipe_tune),
                    iconRes = R.drawable.ic_ui_tune
                ),
                FeedbackCategoryOption(
                    category = FeedbackCategory.BUG,
                    label = stringResource(R.string.feedback_cat_bug),
                    vector = FpsPalVectors.BugReport
                ),
                FeedbackCategoryOption(
                    category = FeedbackCategory.IDEA,
                    label = stringResource(R.string.feedback_cat_idea),
                    iconRes = R.drawable.ic_ui_lightbulb
                )
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categories.forEach { option ->
                    FpsPalChoiceChip(
                        selected = selectedCategory == option.category,
                        onClick = { selectedCategory = option.category },
                        enabled = !isSubmitting,
                        leadingIcon = {
                            if (option.vector != null) {
                                Icon(
                                    imageVector = option.vector,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else if (option.iconRes != null) {
                                Icon(
                                    painter = painterResource(option.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            FeedbackPlatformTextField(
                value = messageText,
                onValueChange = { next ->
                    if (next.length <= FeedbackValidator.MAX_MESSAGE_CHARS) {
                        messageText = next
                    }
                },
                placeholder = stringResource(R.string.feedback_input_placeholder),
                enabled = !isSubmitting
            )

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = FrameSafeColors.Warning
                )
            }

            if (deviceSummaryLabel.isNotBlank()) {
                Text(
                    text = stringResource(R.string.feedback_context_note, deviceSummaryLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onSubmit(selectedCategory, messageText) },
                enabled = !isSubmitting && messageText.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.feedback_sending),
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.feedback_send_action),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

private data class FeedbackCategoryOption(
    val category: FeedbackCategory,
    val label: String,
    val iconRes: Int? = null,
    val vector: ImageVector? = null
)

@Composable
private fun FeedbackPlatformTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean
) {
    var isFocused by remember { mutableStateOf(false) }
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) MaterialTheme.colorScheme.primary else FrameSafeColors.OutlineSubtle
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    EditText(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        background = null
                        gravity = Gravity.TOP or Gravity.START
                        minLines = 3
                        maxLines = 6
                        isSingleLine = false
                        inputType = InputType.TYPE_CLASS_TEXT or
                            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                        filters = arrayOf(InputFilter.LengthFilter(FeedbackValidator.MAX_MESSAGE_CHARS))
                        setPadding(0, 0, 0, 0)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        setTextColor(textColor)
                        setHintTextColor(hintColor)
                        hint = placeholder
                        if (latestValue.isNotEmpty()) {
                            setText(latestValue)
                            setSelection(latestValue.length)
                        }
                        setOnFocusChangeListener { _, hasFocus ->
                            isFocused = hasFocus
                        }
                        addTextChangedListener(object : TextWatcher {
                            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                            override fun afterTextChanged(s: Editable?) {
                                val next = s?.toString().orEmpty()
                                if (next != latestValue) {
                                    latestOnValueChange(next)
                                }
                            }
                        })
                    }
                },
                update = { edit ->
                    edit.isEnabled = enabled
                    edit.setTextColor(textColor)
                    edit.setHintTextColor(hintColor)
                    if (edit.hint?.toString() != placeholder) {
                        edit.hint = placeholder
                    }
                    if (edit.text?.toString() != value) {
                        edit.setText(value)
                        edit.setSelection(value.length.coerceAtMost(edit.text?.length ?: 0))
                    }
                }
            )
        }
    }
}
