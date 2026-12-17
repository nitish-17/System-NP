package com.np.process.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.np.process.R
import com.np.process.domain.navigation.ScreenIcon

@DrawableRes
fun ScreenIcon.toDrawableRes(): Int =
    when (this) {
        ScreenIcon.DASHBOARD -> R.drawable.ic_screen_dashboard
        ScreenIcon.NEXT_ACTIONS -> R.drawable.ic_screen_next_actions
        ScreenIcon.RESPONSIBILITIES -> R.drawable.ic_screen_responsibilities
        ScreenIcon.FOOD -> R.drawable.ic_screen_food
        ScreenIcon.MOVEMENT -> R.drawable.ic_screen_movement
        ScreenIcon.MIND_JOURNAL -> R.drawable.ic_screen_mind_journal
        ScreenIcon.SCRATCHPAD -> R.drawable.ic_screen_scratchpad
        ScreenIcon.HOBBIES -> R.drawable.ic_screen_hobbies
        ScreenIcon.FINANCES -> R.drawable.ic_screen_finances
        ScreenIcon.GROWTH -> R.drawable.ic_screen_growth
        ScreenIcon.PEOPLE -> R.drawable.ic_screen_people
        ScreenIcon.SCREENS_LIST -> R.drawable.ic_screen_screens_list
        ScreenIcon.SETTINGS -> R.drawable.ic_screen_settings
    }

@Composable
fun ScreenIcon.resolveTint(defaultTint: Color): Color =
    if (this == ScreenIcon.NEXT_ACTIONS) {
        if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
            Color.White
        } else {
            Color.Black
        }
    } else {
        defaultTint
    }
