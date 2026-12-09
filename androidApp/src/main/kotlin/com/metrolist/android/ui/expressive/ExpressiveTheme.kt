@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.expressive

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.metrolist.android.ui.theme.systemDynamicColorScheme
import com.metrolist.shared.settings.ThemePaletteStyle
import com.metrolist.shared.ui.theme.DefaultThemeColor
import com.metrolist.shared.ui.theme.MetrolistShapes
import com.metrolist.shared.ui.theme.animateColorScheme
import com.metrolist.shared.ui.theme.themeColorScheme

private val ExpressiveTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 30.sp,
        lineHeight = 35.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.6).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun SyncotubeExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicAlbumColor: Boolean = true,
    albumSeedColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = remember(darkTheme, dynamicAlbumColor, albumSeedColor) {
        when {
            dynamicAlbumColor && albumSeedColor != null ->
                themeColorScheme(
                    seedColor = albumSeedColor,
                    isDark = darkTheme,
                    paletteStyle = ThemePaletteStyle.EXPRESSIVE,
                )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                systemDynamicColorScheme(context, darkTheme)
            else ->
                themeColorScheme(
                    seedColor = DefaultThemeColor,
                    isDark = darkTheme,
                    paletteStyle = ThemePaletteStyle.EXPRESSIVE,
                )
        }
    }

    val motionScheme = MotionScheme.expressive()
    val animatedScheme = animateColorScheme(baseScheme, motionScheme = motionScheme)

    MaterialExpressiveTheme(
        colorScheme = animatedScheme,
        motionScheme = motionScheme,
        shapes = MetrolistShapes,
        typography = ExpressiveTypography,
        content = content,
    )
}

@Composable
fun ExpressiveSystemBarsEffect(darkContent: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = !darkContent
            insets.isAppearanceLightNavigationBars = !darkContent
        }
    }
}
