package com.example.ui.components

import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.data.SegmentJson
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalBailianColors

private const val GRAMMAR_ANNOTATION_TAG = "GRAMMAR_ID"

@Suppress("DEPRECATION")
@Composable
fun AnnotatedSentenceText(
    segments: List<SegmentJson>,
    accentColor: Color,
    selectedGrammarId: String? = null,
    fontSize: TextUnit = 22.sp,
    lineHeight: TextUnit = 32.sp,
    interactive: Boolean = false,
    onGrammarClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extended = LocalBailianColors.current
    val annotated = remember(segments, accentColor, selectedGrammarId) {
        buildAnnotatedString {
            segments.forEach { segment ->
                val gid = segment.grammarId
                if (!gid.isNullOrBlank()) {
                    val isSelected = gid == selectedGrammarId
                    pushStringAnnotation(tag = GRAMMAR_ANNOTATION_TAG, annotation = gid)
                    pushStyle(
                        SpanStyle(
                            color = accentColor,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            textDecoration = TextDecoration.Underline,
                            background = if (isSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent
                        )
                    )
                    append(segment.text)
                    pop()
                    pop()
                } else {
                    append(segment.text)
                }
            }
        }
    }

    val style = TextStyle(
        fontFamily = EditorialSerifFamily,
        fontSize = fontSize,
        lineHeight = lineHeight,
        color = extended.inkPrimary
    )

    if (interactive && onGrammarClick != null) {
        ClickableText(
            text = annotated,
            style = style,
            modifier = modifier,
            onClick = { offset ->
                annotated.getStringAnnotations(
                    tag = GRAMMAR_ANNOTATION_TAG,
                    start = offset,
                    end = offset
                ).firstOrNull()?.let { hit ->
                    onGrammarClick(hit.item)
                }
            }
        )
    } else {
        Text(
            text = annotated,
            style = style,
            modifier = modifier
        )
    }
}
