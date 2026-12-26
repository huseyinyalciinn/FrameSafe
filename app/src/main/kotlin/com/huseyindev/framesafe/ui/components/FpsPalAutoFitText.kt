package com.huseyindev.framesafe.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Single-line auto-fitting Text that smoothly scales down fontSize whenever the text
 * would overflow horizontally, guaranteeing zero mid-word breaks (e.g. "Canava\nr" or
 * "BURADASI\nNIZ") across all 5 languages and 0.85x-1.35x system font scales.
 */
@Composable
fun FpsPalAutoFitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = 8.5.sp
) {
    val baseSize = if (style.fontSize != TextUnit.Unspecified) style.fontSize else 12.sp
    var scaledSize by remember(text, baseSize) { mutableStateOf(baseSize) }
    var readyToDraw by remember(text, baseSize) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        style = style.copy(fontSize = scaledSize),
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.didOverflowWidth && scaledSize.value > minFontSize.value) {
                val nextValue = (scaledSize.value * 0.90f).coerceAtLeast(minFontSize.value)
                if (nextValue < scaledSize.value - 0.05f) {
                    scaledSize = nextValue.sp
                } else {
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        },
        modifier = modifier.drawWithContent {
            if (readyToDraw) {
                drawContent()
            }
        }
    )
}
