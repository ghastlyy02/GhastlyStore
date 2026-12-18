package com.ghastlystore.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * Скругление больших карточек. В «Материале Слопе» углы обнуляются:
 * карточка становится грубым прямоугольником.
 */
val CardShape: RoundedCornerShape
    @Composable get() = if (LocalSlopStyle.current) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(28.dp)
    }
val SmallShape = RoundedCornerShape(16.dp)
val PillShape = RoundedCornerShape(50)
val StarAmber = Color(0xFFFFB300)

/** Сине-зелёная эксклюзивная обводка создателя. */
val GhostBlue = Color(0xFF38D6FF)
val GhostGreen = Color(0xFF42F5C8)

/**
 * Наполняет стандартную схему Material 3 выразительными тональными
 * поверхностями в цвет выбранной палитры: surfaceContainerLow / Container /
 * High / Highest и surfaceDim / surfaceBright получают заметный контраст,
 * а не нейтральный фиолетовый дефолт.
 */
private fun ColorScheme.withExpressiveSurfaces(dark: Boolean): ColorScheme {
    val base = background
    val variant = surfaceVariant
    return if (dark) {
        copy(
            surfaceContainerLowest = base,
            surfaceContainerLow = lerp(base, variant, 0.18f),
            surfaceContainer = lerp(base, variant, 0.30f),
            surfaceContainerHigh = lerp(base, variant, 0.44f),
            surfaceContainerHighest = lerp(base, variant, 0.58f),
            surfaceDim = base,
            surfaceBright = lerp(base, variant, 0.68f)
        )
    } else {
        copy(
            surfaceContainerLowest = lerp(base, Color.White, 0.55f),
            surfaceContainerLow = lerp(base, variant, 0.22f),
            surfaceContainer = lerp(base, variant, 0.38f),
            surfaceContainerHigh = lerp(base, variant, 0.54f),
            surfaceContainerHighest = lerp(base, variant, 0.72f),
            surfaceDim = lerp(base, onBackground, 0.10f),
            surfaceBright = lerp(base, Color.White, 0.35f)
        )
    }
}

// ---------------- Pixel Ocean (сине-мятная) ----------------

private val OceanLight = lightColorScheme(
    primary = Color(0xFF006A60),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9FF2E4),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A635F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E2),
    onSecondaryContainer = Color(0xFF06201B),
    tertiary = Color(0xFF3D6473),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC1E9FB),
    onTertiaryContainer = Color(0xFF001F29),
    background = Color(0xFFF5FBF9),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFF5FBF9),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDAE5E1),
    onSurfaceVariant = Color(0xFF3F4946),
    outline = Color(0xFF6F7976),
    outlineVariant = Color(0xFFBEC9C5),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
).withExpressiveSurfaces(dark = false)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF82D5C8),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF9FF2E4),
    secondary = Color(0xFFB0CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF324B47),
    onSecondaryContainer = Color(0xFFCCE8E2),
    tertiary = Color(0xFFA5CDDF),
    onTertiary = Color(0xFF073543),
    tertiaryContainer = Color(0xFF244C5A),
    onTertiaryContainer = Color(0xFFC1E9FB),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDDE4E1),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDDE4E1),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C5),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4946),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
).withExpressiveSurfaces(dark = true)

// ---------------- Pixel Lavender (пастельная сирень) ----------------

private val LavenderLight = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    background = Color(0xFFFDF7FF),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFDF7FF),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EB),
    onSurfaceVariant = Color(0xFF49454E),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4CF),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
).withExpressiveSurfaces(dark = false)

private val LavenderDark = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF141218),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF49454E),
    onSurfaceVariant = Color(0xFFCAC4CF),
    outline = Color(0xFF948F99),
    outlineVariant = Color(0xFF49454E),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
).withExpressiveSurfaces(dark = true)

// ---------------- Pixel Matcha (оливково-персиковая) ----------------

private val MatchaLight = lightColorScheme(
    primary = Color(0xFF53622F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E8AE),
    onPrimaryContainer = Color(0xFF181E00),
    secondary = Color(0xFF5C6147),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E5C7),
    onSecondaryContainer = Color(0xFF191E0C),
    tertiary = Color(0xFF7E5636),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBC5),
    onTertiaryContainer = Color(0xFF2F1500),
    background = Color(0xFFFAFBEF),
    onBackground = Color(0xFF1A1C16),
    surface = Color(0xFFFAFBEF),
    onSurface = Color(0xFF1A1C16),
    surfaceVariant = Color(0xFFE2E4D0),
    onSurfaceVariant = Color(0xFF45483A),
    outline = Color(0xFF75786A),
    outlineVariant = Color(0xFFC6C8B4),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
).withExpressiveSurfaces(dark = false)

private val MatchaDark = darkColorScheme(
    primary = Color(0xFFBBCB8D),
    onPrimary = Color(0xFF2B3400),
    primaryContainer = Color(0xFF404B16),
    onPrimaryContainer = Color(0xFFD7E8AE),
    secondary = Color(0xFFC5C9AC),
    onSecondary = Color(0xFF2E331D),
    secondaryContainer = Color(0xFF454A32),
    onSecondaryContainer = Color(0xFFE1E5C7),
    tertiary = Color(0xFFFFB68B),
    onTertiary = Color(0xFF482100),
    tertiaryContainer = Color(0xFF693C1E),
    onTertiaryContainer = Color(0xFFFFDBC5),
    background = Color(0xFF12140D),
    onBackground = Color(0xFFE3E4D5),
    surface = Color(0xFF12140D),
    onSurface = Color(0xFFE3E4D5),
    surfaceVariant = Color(0xFF45483A),
    onSurfaceVariant = Color(0xFFC6C8B4),
    outline = Color(0xFF8F9282),
    outlineVariant = Color(0xFF45483A),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
).withExpressiveSurfaces(dark = true)

// ---------------- Pixel Coral (кораллово-розовый закат) ----------------

private val CoralLight = lightColorScheme(
    primary = Color(0xFF9C4146),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDADA),
    onPrimaryContainer = Color(0xFF40000A),
    secondary = Color(0xFF775656),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDAD8),
    onSecondaryContainer = Color(0xFF2C1515),
    tertiary = Color(0xFF8B5000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2D1600),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF221919),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF221919),
    surfaceVariant = Color(0xFFF5DDDC),
    onSurfaceVariant = Color(0xFF524343),
    outline = Color(0xFF857372),
    outlineVariant = Color(0xFFD8C2C1),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
).withExpressiveSurfaces(dark = false)

private val CoralDark = darkColorScheme(
    primary = Color(0xFFFFB3B4),
    onPrimary = Color(0xFF5F131A),
    primaryContainer = Color(0xFF7D2A30),
    onPrimaryContainer = Color(0xFFFFDADA),
    secondary = Color(0xFFE7BDBB),
    onSecondary = Color(0xFF442A2A),
    secondaryContainer = Color(0xFF5D3F3F),
    onSecondaryContainer = Color(0xFFFFDAD8),
    tertiary = Color(0xFFFFB870),
    onTertiary = Color(0xFF492800),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFF1A1111),
    onBackground = Color(0xFFF0DEDD),
    surface = Color(0xFF1A1111),
    onSurface = Color(0xFFF0DEDD),
    surfaceVariant = Color(0xFF524343),
    onSurfaceVariant = Color(0xFFD8C2C1),
    outline = Color(0xFFA08C8B),
    outlineVariant = Color(0xFF524343),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
).withExpressiveSurfaces(dark = true)

// ---------------- Pixel Sky (небесно-голубой бриз) ----------------

private val SkyLight = lightColorScheme(
    primary = Color(0xFF0B57D0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF545F71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E3F8),
    onSecondaryContainer = Color(0xFF111C2B),
    tertiary = Color(0xFF00639B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC2E7FF),
    onTertiaryContainer = Color(0xFF001D33),
    background = Color(0xFFF8F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C7CF),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
).withExpressiveSurfaces(dark = false)

private val SkyDark = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFBCC7DB),
    onSecondary = Color(0xFF263141),
    secondaryContainer = Color(0xFF3C4758),
    onSecondaryContainer = Color(0xFFD8E3F8),
    tertiary = Color(0xFF7FCFFF),
    onTertiary = Color(0xFF003355),
    tertiaryContainer = Color(0xFF004A77),
    onTertiaryContainer = Color(0xFFC2E7FF),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE1E2E8),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE1E2E8),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C7CF),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
).withExpressiveSurfaces(dark = true)

// ---------------- Pixel Honey (тёплый медово-золотой) ----------------

private val HoneyLight = lightColorScheme(
    primary = Color(0xFF7A5900),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDF9E),
    onPrimaryContainer = Color(0xFF261A00),
    secondary = Color(0xFF685E3F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0E2BD),
    onSecondaryContainer = Color(0xFF221B04),
    tertiary = Color(0xFF4A6363),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCE8E6),
    onTertiaryContainer = Color(0xFF05201F),
    background = Color(0xFFFFF9EE),
    onBackground = Color(0xFF1F1B10),
    surface = Color(0xFFFFF9EE),
    onSurface = Color(0xFF1F1B10),
    surfaceVariant = Color(0xFFECE1CF),
    onSurfaceVariant = Color(0xFF4D4639),
    outline = Color(0xFF7F7667),
    outlineVariant = Color(0xFFD0C5B4),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6)
).withExpressiveSurfaces(dark = false)

private val HoneyDark = darkColorScheme(
    primary = Color(0xFFF2C14E),
    onPrimary = Color(0xFF402D00),
    primaryContainer = Color(0xFF5C4200),
    onPrimaryContainer = Color(0xFFFFDF9E),
    secondary = Color(0xFFD1C5A4),
    onSecondary = Color(0xFF37301A),
    secondaryContainer = Color(0xFF4F4630),
    onSecondaryContainer = Color(0xFFF0E2BD),
    tertiary = Color(0xFFB3CCCA),
    onTertiary = Color(0xFF1E3534),
    tertiaryContainer = Color(0xFF354C4B),
    onTertiaryContainer = Color(0xFFCCE8E6),
    background = Color(0xFF16130A),
    onBackground = Color(0xFFE9E2D3),
    surface = Color(0xFF16130A),
    onSurface = Color(0xFFE9E2D3),
    surfaceVariant = Color(0xFF4D4639),
    onSurfaceVariant = Color(0xFFD0C5B4),
    outline = Color(0xFF998E7E),
    outlineVariant = Color(0xFF4D4639),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
).withExpressiveSurfaces(dark = true)

private fun schemeFor(theme: UiTheme, dark: Boolean): ColorScheme = when (theme) {
    UiTheme.OCEAN -> if (dark) OceanDark else OceanLight
    UiTheme.LAVENDER -> if (dark) LavenderDark else LavenderLight
    UiTheme.MATCHA -> if (dark) MatchaDark else MatchaLight
    UiTheme.CORAL -> if (dark) CoralDark else CoralLight
    UiTheme.SKY -> if (dark) SkyDark else SkyLight
    UiTheme.HONEY -> if (dark) HoneyDark else HoneyLight
}

// ------------------------------------------------------ «Материал Слоп»

/** Кислотные цвета «слопа» — вырвиглазно и нарочито плохо. */
val SlopLime = Color(0xFFC6FF00)
val SlopOlive = Color(0xFF9E9D24)
val SlopMagenta = Color(0xFFFF00FF)
val SlopOrange = Color(0xFFFF6D00)
val SlopInk = Color(0xFF141400)

/**
 * Грязно-болотная схема: ядовито-жёлтая заливка, кислотная маджента
 * и оранжево-чёрные обводки. Светлая принудительно, чтобы «слоп» было
 * видно на любой системе.
 */
private val SlopScheme = lightColorScheme(
    primary = SlopOlive,
    onPrimary = Color(0xFF000000),
    primaryContainer = SlopLime,
    onPrimaryContainer = SlopInk,
    secondary = SlopMagenta,
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFFFF7AF0),
    onSecondaryContainer = SlopInk,
    tertiary = SlopOrange,
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFFFFB84D),
    onTertiaryContainer = SlopInk,
    background = Color(0xFFDDD97A),
    onBackground = SlopInk,
    surface = Color(0xFFE6E07A),
    onSurface = SlopInk,
    surfaceVariant = SlopLime,
    onSurfaceVariant = SlopInk,
    surfaceContainerLowest = Color(0xFFF2EC9A),
    surfaceContainerLow = Color(0xFFE9E38A),
    surfaceContainer = Color(0xFFDED86F),
    surfaceContainerHigh = Color(0xFFD3CC52),
    surfaceContainerHighest = SlopLime,
    surfaceDim = Color(0xFFB9B246),
    surfaceBright = Color(0xFFFFFF9E),
    outline = SlopOrange,
    outlineVariant = SlopInk,
    error = Color(0xFFE0003A),
    onError = Color(0xFFFFFF00),
    errorContainer = Color(0xFFFF00AA),
    onErrorContainer = Color(0xFF000000)
)

/** Углы нулевые: всё прямоугольное, острое и неудобное. */
private val SlopShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

/** Кривые шрифты: засечки в заголовках и моноширинный текст. */
private val SlopTypography = Typography(
    displayLarge = Typography().displayLarge.copy(fontFamily = FontFamily.Serif),
    displayMedium = Typography().displayMedium.copy(fontFamily = FontFamily.Serif),
    displaySmall = Typography().displaySmall.copy(fontFamily = FontFamily.Serif),
    headlineLarge = Typography().headlineLarge.copy(fontFamily = FontFamily.Serif),
    headlineMedium = Typography().headlineMedium.copy(fontFamily = FontFamily.Serif),
    headlineSmall = Typography().headlineSmall.copy(fontFamily = FontFamily.Serif),
    titleLarge = Typography().titleLarge.copy(fontFamily = FontFamily.Serif),
    titleMedium = Typography().titleMedium.copy(fontFamily = FontFamily.Monospace),
    titleSmall = Typography().titleSmall.copy(fontFamily = FontFamily.Monospace),
    bodyLarge = Typography().bodyLarge.copy(fontFamily = FontFamily.Monospace),
    bodyMedium = Typography().bodyMedium.copy(fontFamily = FontFamily.Monospace),
    bodySmall = Typography().bodySmall.copy(fontFamily = FontFamily.Monospace),
    labelLarge = Typography().labelLarge.copy(fontFamily = FontFamily.Monospace),
    labelMedium = Typography().labelMedium.copy(fontFamily = FontFamily.Monospace),
    labelSmall = Typography().labelSmall.copy(fontFamily = FontFamily.Monospace)
)

/** true, когда включён «Материал Слоп»: используется для перекоса и рамок. */
val LocalSlopStyle = compositionLocalOf { false }

/**
 * Перекос «слопа»: у каждой карточки свой угол, поэтому интерфейс
 * выглядит так, будто его собрали пьяными. Живёт в фазе отрисовки.
 */
fun Modifier.slopTilt(seed: Int = 0): Modifier = composed {
    val slop = LocalSlopStyle.current
    if (!slop) {
        this
    } else {
        val angle = if (seed % 2 == 0) -1.8f else 1.5f
        this.graphicsLayer { rotationZ = angle }
    }
}

/**
 * Двойная оранжево-чёрная рамка в 3.dp — главный признак «слопа».
 * Обычная тема не получает ни рамки, ни смещённой тени.
 */
fun Modifier.slopFrame(seed: Int = 0): Modifier = composed {
    val slop = LocalSlopStyle.current
    if (!slop) {
        this
    } else {
        this
            .border(3.dp, SlopOrange)
            .border(1.dp, SlopInk)
            .graphicsLayer {
                // Резкая смещённая тень без размытия.
                shadowElevation = 0f
                translationX = if (seed % 2 == 0) 3f else -3f
                translationY = 3f
            }
    }
}

/** Длительность плавного перехода цветов при смене темы/палитры. */
private const val ThemeColorTransitionMs = 360

/** Плавно перекрашивает все ключевые роли Material 3 при смене темы. */
@Composable
private fun animatedExpressiveScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = ThemeColorTransitionMs)
    val primary by animateColorAsState(target.primary, spec, label = "themePrimary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "themeOnPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "themePrimaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "themeOnPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "themeSecondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "themeOnSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "themeSecondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "themeOnSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "themeTertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "themeOnTertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "themeTertiaryContainer")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "themeOnTertiaryContainer")
    val background by animateColorAsState(target.background, spec, label = "themeBackground")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "themeOnBackground")
    val surface by animateColorAsState(target.surface, spec, label = "themeSurface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "themeOnSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "themeSurfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "themeOnSurfaceVariant")
    val outline by animateColorAsState(target.outline, spec, label = "themeOutline")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "themeOutlineVariant")
    val error by animateColorAsState(target.error, spec, label = "themeError")
    val onError by animateColorAsState(target.onError, spec, label = "themeOnError")
    val errorContainer by animateColorAsState(target.errorContainer, spec, label = "themeErrorContainer")
    val onErrorContainer by animateColorAsState(target.onErrorContainer, spec, label = "themeOnErrorContainer")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "themeSurfaceLowest")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "themeSurfaceLow")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "themeSurfaceContainer")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "themeSurfaceHigh")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "themeSurfaceHighest")
    val surfaceDim by animateColorAsState(target.surfaceDim, spec, label = "themeSurfaceDim")
    val surfaceBright by animateColorAsState(target.surfaceBright, spec, label = "themeSurfaceBright")
    val inverseSurface by animateColorAsState(target.inverseSurface, spec, label = "themeInverseSurface")
    val inverseOnSurface by animateColorAsState(target.inverseOnSurface, spec, label = "themeInverseOnSurface")
    val inversePrimary by animateColorAsState(target.inversePrimary, spec, label = "themeInversePrimary")
    val scrim by animateColorAsState(target.scrim, spec, label = "themeScrim")
    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceDim = surfaceDim,
        surfaceBright = surfaceBright,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        inversePrimary = inversePrimary,
        scrim = scrim
    )
}

@Composable
fun GhastlyTheme(
    theme: UiTheme = UiTheme.OCEAN,
    darkTheme: Boolean = isSystemInDarkTheme(),
    slop: Boolean = false,
    content: @Composable () -> Unit
) {
    val targetScheme = if (slop) SlopScheme else schemeFor(theme, darkTheme)
    val animatedScheme = if (slop) targetScheme else animatedExpressiveScheme(targetScheme)
    CompositionLocalProvider(LocalSlopStyle provides slop) {
        MaterialTheme(
            colorScheme = animatedScheme,
            shapes = if (slop) SlopShapes else Shapes(),
            typography = if (slop) SlopTypography else Typography(),
            content = content
        )
    }
}

/** Мягкий градиент-акцент в стиле Pixel. */
@Composable
fun accentGradient(): Brush = Brush.linearGradient(
    colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary
    )
)

@Composable
fun softGradient(): Brush = Brush.linearGradient(
    colors = listOf(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    )
)

/** Палитра для выбора цвета панельки за аватаркой. */
val bannerColorChoices: List<Long> = listOf(
    0L,
    0xFF006A60,
    0xFF6750A4,
    0xFF53622F,
    0xFF0B57D0,
    0xFFB03A48
)
