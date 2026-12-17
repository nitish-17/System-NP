package com.np.process.ui.navigation

import androidx.annotation.DrawableRes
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
