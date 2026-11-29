package com.universal.player.ui

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun rememberIsTvDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) { isTelevisionDevice(context) }
}

fun isTelevisionDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
}

/**
 * Adds crisp TV D-pad focus scaling and a glowing focus border while preserving standard
 * touch ripple clicks for phones and tablets.
 */
fun Modifier.tvFocusableSurface(
    shape: Shape = RoundedCornerShape(16.dp),
    unfocusedBorderColor: Color = Color.Transparent,
    unfocusedBorderWidth: Dp = 1.dp,
    focusedScale: Float = 1.03f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        animationSpec = spring(stiffness = 450f),
        label = "tv_focus_scale"
    )
    val borderColor = if (isFocused) {
        MaterialTheme.colorScheme.primary
    } else {
        unfocusedBorderColor
    }
    val borderWidth = if (isFocused) 2.5.dp else unfocusedBorderWidth

    var mod = this
        .scale(scale)
        .border(borderWidth, borderColor, shape)
        .clip(shape)
        .onFocusChanged { state -> isFocused = state.isFocused }

    mod = if (onClick != null) {
        mod.clickable(onClick = onClick)
    } else {
        mod.focusable()
    }
    mod
}
