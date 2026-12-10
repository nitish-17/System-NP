package com.np.process.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// State: state/_app.md#4-design--interaction-system
val PrimaryLight = Color(0xFF1F6FEB)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFE7F0FE)
val OnPrimaryContainerLight = Color(0xFF0B3B8C)

val SecondaryLight = Color(0xFF57606A)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFEAEEF2)
val OnSecondaryContainerLight = Color(0xFF24292F)

val BackgroundLight = Color(0xFFF6F7F9)
val OnBackgroundLight = Color(0xFF1B1F23)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF1B1F23)
val SurfaceVariantLight = Color(0xFFEDEFF3)
val OnSurfaceVariantLight = Color(0xFF57606A)
val SurfaceContainerLowLight = Color(0xFFFBFBFC)
val SurfaceContainerHighLight = Color(0xFFECEEF2)

val OutlineLight = Color(0xFFD0D7DE)
val OutlineVariantLight = Color(0xFFE5E8EC)
val ErrorLight = Color(0xFFC93B3B)
val OnErrorLight = Color(0xFFFFFFFF)

val PrimaryDark = Color(0xFF6CA8FF)
val OnPrimaryDark = Color(0xFF0A244D)
val PrimaryContainerDark = Color(0xFF1A355B)
val OnPrimaryContainerDark = Color(0xFFD9E9FF)

val SecondaryDark = Color(0xFF9EA7B3)
val OnSecondaryDark = Color(0xFF1B1F24)
val SecondaryContainerDark = Color(0xFF272C33)
val OnSecondaryContainerDark = Color(0xFFDCE1E8)

val BackgroundDark = Color(0xFF141619)
val OnBackgroundDark = Color(0xFFE8ECF1)
val SurfaceDark = Color(0xFF1C1F24)
val OnSurfaceDark = Color(0xFFE8ECF1)
val SurfaceVariantDark = Color(0xFF252930)
val OnSurfaceVariantDark = Color(0xFF9EA7B3)
val SurfaceContainerLowDark = Color(0xFF181B1F)
val SurfaceContainerHighDark = Color(0xFF282C33)

val OutlineDark = Color(0xFF353B45)
val OutlineVariantDark = Color(0xFF282D35)
val ErrorDark = Color(0xFFF08A8A)
val OnErrorDark = Color(0xFF4F1111)

// Semantic status and tag tokens tuned for Things 3-style quiet legibility in Light & Dark modes.
val SuccessLight = Color(0xFF1A7F37)
val OnSuccessLight = Color(0xFFFFFFFF)
val SuccessContainerLight = Color(0xFFE6F4EA)
val OnSuccessContainerLight = Color(0xFF115E29)

val SuccessDark = Color(0xFF56D364)
val OnSuccessDark = Color(0xFF0B2E13)
val SuccessContainerDark = Color(0xFF153821)
val OnSuccessContainerDark = Color(0xFFA7F3B5)

val WarningLight = Color(0xFF9A6700)
val WarningContainerLight = Color(0xFFFFF4D6)
val OnWarningContainerLight = Color(0xFF6B4700)

val WarningDark = Color(0xFFE3B341)
val WarningContainerDark = Color(0xFF3A2C10)
val OnWarningContainerDark = Color(0xFFFBE29D)

val DangerContainerLight = Color(0xFFFDECEC)
val OnDangerContainerLight = Color(0xFF8C1D1D)

val DangerContainerDark = Color(0xFF3F1A1D)
val OnDangerContainerDark = Color(0xFFFAD2D2)

val TagContainerLight = Color(0xFFEDEFF3)
val OnTagContainerLight = Color(0xFF47505A)

val TagContainerDark = Color(0xFF272C34)
val OnTagContainerDark = Color(0xFFB4BCC8)

val CardBorderLight = Color(0xFFE3E7ED)
val HairlineDividerLight = Color(0xFFE8ECF0)

val CardBorderDark = Color(0xFF2B303A)
val HairlineDividerDark = Color(0xFF262B34)

@Immutable
data class ProcessSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val mutedTagContainer: Color,
    val onMutedTagContainer: Color,
    val cardBorder: Color,
    val hairlineDivider: Color,
)

val LightProcessSemanticColors =
    ProcessSemanticColors(
        success = SuccessLight,
        onSuccess = OnSuccessLight,
        successContainer = SuccessContainerLight,
        onSuccessContainer = OnSuccessContainerLight,
        warning = WarningLight,
        warningContainer = WarningContainerLight,
        onWarningContainer = OnWarningContainerLight,
        danger = ErrorLight,
        onDanger = OnErrorLight,
        dangerContainer = DangerContainerLight,
        onDangerContainer = OnDangerContainerLight,
        infoContainer = PrimaryContainerLight,
        onInfoContainer = OnPrimaryContainerLight,
        mutedTagContainer = TagContainerLight,
        onMutedTagContainer = OnTagContainerLight,
        cardBorder = CardBorderLight,
        hairlineDivider = HairlineDividerLight,
    )

val DarkProcessSemanticColors =
    ProcessSemanticColors(
        success = SuccessDark,
        onSuccess = OnSuccessDark,
        successContainer = SuccessContainerDark,
        onSuccessContainer = OnSuccessContainerDark,
        warning = WarningDark,
        warningContainer = WarningContainerDark,
        onWarningContainer = OnWarningContainerDark,
        danger = ErrorDark,
        onDanger = OnErrorDark,
        dangerContainer = DangerContainerDark,
        onDangerContainer = OnDangerContainerDark,
        infoContainer = PrimaryContainerDark,
        onInfoContainer = OnPrimaryContainerDark,
        mutedTagContainer = TagContainerDark,
        onMutedTagContainer = OnTagContainerDark,
        cardBorder = CardBorderDark,
        hairlineDivider = HairlineDividerDark,
    )

val LocalProcessColors = staticCompositionLocalOf { LightProcessSemanticColors }
