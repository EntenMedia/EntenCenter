package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalEntenPalette

/**
 * Ressourcenschonende D-Pad-Fokus-Karte ohne doppelte Fokus-Knoten,
 * ohne unnötige offscreen-Clip-Layer und ohne Dauer-Animationen.
 */
@Composable
fun TvFocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "tv_focus_card",
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color? = null,
    borderWidthUnfocused: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val palette = LocalEntenPalette.current
    var isFocused by remember { mutableStateOf(false) }
    val bg = containerColor ?: if (isFocused) palette.surfaceElevated else palette.surface
    val borderColor = if (isFocused) palette.focusRing else palette.border
    val borderWidth = if (isFocused) 2.5.dp else borderWidthUnfocused
    val borderStroke = remember(borderWidth, borderColor) {
        if (borderWidth > 0.dp) BorderStroke(borderWidth, borderColor) else null
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .background(bg, shape)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(contentPadding),
        content = { content(isFocused) }
    )
}

@Composable
fun EntenPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "enten_primary_button",
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = LocalEntenPalette.current
    var isFocused by remember { mutableStateOf(false) }
    val focusBorder = remember(isFocused, palette.textPrimary) {
        if (isFocused) BorderStroke(2.5.dp, palette.textPrimary) else null
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent400,
            contentColor = palette.onAccent
        ),
        border = focusBorder,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .onFocusChanged { isFocused = it.isFocused }
    ) {
        content()
    }
}

@Composable
fun EntenSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "enten_secondary_button",
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = LocalEntenPalette.current
    var isFocused by remember { mutableStateOf(false) }
    val borderStroke = remember(isFocused, palette.focusRing, palette.borderStrong) {
        BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) palette.focusRing else palette.borderStrong
        )
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.surfaceElevated,
            contentColor = palette.textPrimary
        ),
        border = borderStroke,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .onFocusChanged { isFocused = it.isFocused }
    ) {
        content()
    }
}
