package com.np.process.ui.navigation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.np.process.domain.navigation.ScreenIconRef

@Composable
fun ScreenIconGlyph(
    icon: ScreenIconRef,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    when (icon) {
        is ScreenIconRef.Library ->
            Icon(
                imageVector = resolveLibraryImageVector(icon.key),
                contentDescription = contentDescription,
                tint = tint,
                modifier = modifier,
            )
    }
}
