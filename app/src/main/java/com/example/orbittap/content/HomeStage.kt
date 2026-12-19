package com.example.orbittap.content

import android.content.Context
import android.media.SoundPool
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orbittap.R
import com.example.orbittap.themes.LocalOrbitTheme
import com.example.orbittap.themes.OrbitMotif
import com.example.orbittap.themes.OrbitThemeBackdrop
import com.example.orbittap.themes.OrbitThemes
import com.example.orbittap.themes.PlayerIdentity
import com.pico.spatial.core.ecs.AttachmentPanelComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.TextFieldDefaults
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.panelSize
import kotlin.random.Random
import kotlinx.coroutines.delay

private val PanelSky = Color(0xFF45C7F2)
private val PanelViolet = Color(0xFF8D72E8)
private val DeepNavy = Color(0xFF17264F)
private val SoftWhite = Color(0xFFF8FCFF)
private val TargetCoral = Color(0xFFFF6650)
private val BonusGold = Color(0xFFFFC93C)
private val StartMint = Color(0xFF28C99E)
private val CorrectGreen = Color(0xFF2ECC71)
private val WrongRose = Color(0xFFFF5A7A)
private val FriendPurple = Color(0xFF9B5DE5)
private val LeaderboardBlue = Color(0xFF277DA1)
private val ShieldBlue = Color(0xFF35A7FF)

private val TilePalette = listOf(
    Color(0xFF09A8D8),
    Color(0xFF20C98A),
    Color(0xFF8A34E6),
    Color(0xFFF24479),
    Color(0xFFE02FC8),
    Color(0xFFFF991E),
    Color(0xFF19C7C0),
    Color(0xFF7ED321),
    Color(0xFFA483F4),
    Color(0xFF00B9E8),
    Color(0xFF42D96B),
    Color(0xFFB13BFF),
    Color(0xFFFF4F93),
    Color(0xFFFFB300),
    Color(0xFF38D8F0),
    Color(0xFFE93CA9),
    Color(0xFF0091EA),
    Color(0xFF8F45E8),
    Color(0xFF00D6B8),
    Color(0xFFF2D72E),
    Color(0xFFFF7438),
)

private val CorrectPraises = listOf(
    "Correct! Nice memory.",
    "You got it!",
    "Great tap!",
    "Brilliant pattern power!",
    "Perfect move!",
)

private val LevelPraises = listOf(
    "Level up! Your memory is glowing.",
    "Pattern cleared! Amazing focus.",
    "Level complete! Keep the streak alive.",
    "Fantastic! The next pattern awaits.",
)

private val WrongEncouragement = listOf(
    "Almost! Great effort.",
    "Good try! One more run?",
    "So close! Your memory is training.",
    "Nice attempt! Ready to climb again?",
)

private enum class GamePhase {
    Home,
    Ready,
    Showing,
    Input,
    GameOver,
    Leaderboard,
    FriendSetup,
    FriendDirectory,
    FriendMatch,
    FriendHandoff,
    FriendResult,
    FriendRematch,
}

private enum class PlayMode {
    Solo,
    FriendOne,
    FriendTwo,
}

private enum class FeedbackKind {
    None,
    Correct,
    Wrong,
    LevelUp,
    Unlock,
    Shield,
}

private data class ScoreEntry(val name: String, val score: Int, val level: Int)

private data class PlayerDirectoryEntry(
    val name: String,
    val country: String,
    val localFriend: Boolean = false,
)

private fun randomSimulatedOpponentTargetLevel(): Int {
    val roll = Random.nextInt(100)
    return when {
        roll < 10 -> 6
        roll < 35 -> 7
        roll < 65 -> 8
        roll < 86 -> 9
        roll < 96 -> 10
        else -> 11
    }
}

private fun simulatedOpponentLevelDurationMs(level: Int): Long {
    val playbackEstimateMs = 720L + level * 520L
    val inputEstimateMs = (inputTimeLimitMs(level) * 0.58f).toLong()
    return playbackEstimateMs + inputEstimateMs + 650L
}

private data class DuelPlayerUi(
    val name: String,
    val country: String,
    val score: Int,
    val level: Int,
    val shieldText: String,
    val status: String,
    val active: Boolean,
)

private val CountryOptions = listOf(
    "Philippines",
    "United States",
    "Japan",
    "South Korea",
    "Singapore",
    "United Kingdom",
    "Canada",
    "Australia",
    "Germany",
    "Brazil",
    "Other",
)

private fun defaultPlayerDirectory(): List<PlayerDirectoryEntry> = listOf(
    PlayerDirectoryEntry("Mika", "Philippines"),
    PlayerDirectoryEntry("Jay", "Philippines"),
    PlayerDirectoryEntry("Luna", "Japan"),
    PlayerDirectoryEntry("Hiro", "Japan"),
    PlayerDirectoryEntry("Minho", "South Korea"),
    PlayerDirectoryEntry("Sophia", "United States"),
    PlayerDirectoryEntry("Ethan", "Canada"),
    PlayerDirectoryEntry("Ava", "Australia"),
    PlayerDirectoryEntry("Noah", "United Kingdom"),
    PlayerDirectoryEntry("Mia", "Germany"),
    PlayerDirectoryEntry("Luca", "Brazil"),
    PlayerDirectoryEntry("Zara", "Singapore"),
)


private fun tileCountForLevel(level: Int): Int = when {
    level >= 30 -> 33
    level >= 28 -> 30
    level >= 25 -> 27
    level >= 22 -> 24
    level >= 19 -> 21
    level >= 16 -> 18
    level >= 13 -> 15
    level >= 10 -> 12
    else -> 9
}

private fun milestoneForTile(index: Int): Int = when (index) {
    in 9..11 -> 10
    in 12..14 -> 13
    in 15..17 -> 16
    in 18..20 -> 19
    in 21..23 -> 22
    in 24..26 -> 25
    in 27..29 -> 28
    in 30..32 -> 30
    else -> 1
}

private fun expansionOrder(index: Int): Int = when (index) {
    in 9..11 -> index - 9
    in 12..14 -> index - 12
    in 15..17 -> index - 15
    in 18..20 -> index - 18
    in 21..23 -> index - 21
    in 24..26 -> index - 24
    in 27..29 -> index - 27
    in 30..32 -> index - 30
    else -> 0
}

private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + c1 * t * t
}

private fun tilePopScale(index: Int, expansionMilestone: Int, expansionProgress: Float): Float {
    if (milestoneForTile(index) != expansionMilestone) return 1f
    val local = (expansionProgress * 1.45f - expansionOrder(index) * 0.18f).coerceIn(0f, 1f)
    val eased = easeOutBack(local)
    return (0.08f + 0.92f * eased).coerceAtLeast(0.05f)
}

private fun inputTimeLimitMs(level: Int): Long =
    maxOf(5000L, 3000L + level * 700L)

private fun clockText(remainingMs: Long, active: Boolean): String {
    if (!active) return "--"
    val tenths = (remainingMs + 99L) / 100L
    return "${tenths / 10L}.${tenths % 10L}"
}

private fun randomPattern(length: Int, tileCount: Int, avoidFirst: Int = -1): List<Int> {
    val result = mutableListOf<Int>()
    repeat(length) { position ->
        var tile = Random.nextInt(tileCount)
        var guard = 0
        while (guard < 30 && ((position == 0 && tile == avoidFirst) ||
                (position >= 2 && result[position - 1] == tile && result[position - 2] == tile))
        ) {
            tile = Random.nextInt(tileCount)
            guard += 1
        }
        result += tile
    }
    return result
}

private fun cleanPlayerName(raw: String): String =
    raw.replace("|", " ").replace(";", " ").replace("\n", " ").trim().take(16)

private fun encodePlayerDirectory(players: List<PlayerDirectoryEntry>): String =
    players.take(15).joinToString(";") { "${it.name}|${it.country}|${if (it.localFriend) "1" else "0"}" }

private fun decodePlayerDirectory(raw: String?): List<PlayerDirectoryEntry> =
    raw.orEmpty().split(';')
        .mapNotNull { entry ->
            val parts = entry.split('|')
            if (parts.size == 3) {
                PlayerDirectoryEntry(parts[0], parts[1], parts[2] == "1")
            } else {
                null
            }
        }
        .take(15)

private fun decodeLeaderboard(raw: String?): List<ScoreEntry> =
    raw.orEmpty().split(';')
        .mapNotNull { entry ->
            val parts = entry.split('|')
            if (parts.size == 3) {
                ScoreEntry(parts[0], parts[1].toIntOrNull() ?: 0, parts[2].toIntOrNull() ?: 1)
            } else {
                null
            }
        }
        .sortedWith(compareByDescending<ScoreEntry> { it.score }.thenByDescending { it.level })
        .take(5)

private fun encodeLeaderboard(entries: List<ScoreEntry>): String =
    entries.take(5).joinToString(";") { "${it.name}|${it.score}|${it.level}" }

private fun withNewScore(entries: List<ScoreEntry>, entry: ScoreEntry): List<ScoreEntry> =
    (entries + entry)
        .sortedWith(compareByDescending<ScoreEntry> { it.score }.thenByDescending { it.level })
        .take(5)

private fun blendColor(start: Color, end: Color, fraction: Float): Color {
    val amount = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * amount,
        green = start.green + (end.green - start.green) * amount,
        blue = start.blue + (end.blue - start.blue) * amount,
        alpha = start.alpha + (end.alpha - start.alpha) * amount,
    )
}

private fun clayBrush(color: Color): Brush = Brush.verticalGradient(
    listOf(
        blendColor(color, Color.White, 0.38f),
        color,
        blendColor(color, Color.Black, 0.18f),
    ),
)

@Composable
private fun ClaySurface(
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    enabled: Boolean = true,
    borderWidthDp: Int = 2,
    borderColor: Color = Color.White.copy(alpha = 0.42f),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "clayPressScale",
    )
    val elevation by animateFloatAsState(
        targetValue = if (pressed) 3f else 10f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "clayPressElevation",
    )
    var surfaceModifier = modifier
        .scale(pressScale)
        .shadow(elevation.dp, shape, clip = false)
        .clip(shape)
        .background(clayBrush(color))
        .border(borderWidthDp.dp, borderColor, shape)
    if (onClick != null) {
        surfaceModifier = surfaceModifier.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
    }
    Box(
        modifier = surfaceModifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.42f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.20f),
                        ),
                    ),
                ),
        )
        content()
    }
}

@Composable
private fun MenuButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    widthDp: Int = 300,
    heightDp: Int = 62,
    fontSizeSp: Int = 20,
) {
    val theme = LocalOrbitTheme.current
    ClaySurface(
        color = color,
        shape = RoundedCornerShape((heightDp / 2).dp),
        borderWidthDp = 3,
        borderColor = theme.hudBorder.copy(alpha = 0.72f),
        modifier = Modifier
            .width(widthDp.dp)
            .height(heightDp.dp)
            .semantics { contentDescription = label },
        onClick = onClick,
    ) {
        Text(
            text = label,
            color = SoftWhite,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BottomNav(
    onHome: () -> Unit,
    onLeaderboard: () -> Unit,
    onFriend: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(58.dp),
    ) {
        MenuButton("Home", LeaderboardBlue, onHome, widthDp = 150, heightDp = 52, fontSizeSp = 16)
        MenuButton("Leaderboard", FriendPurple, onLeaderboard, widthDp = 178, heightDp = 52, fontSizeSp = 16)
        MenuButton("Friend duel", StartMint, onFriend, widthDp = 168, heightDp = 52, fontSizeSp = 16)
    }
}

@Composable
private fun CountrySelector(
    label: String,
    country: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    countryWidthDp: Int = 190,
) {
    val theme = LocalOrbitTheme.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = theme.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(88.dp),
        )
        MenuButton("<", LeaderboardBlue, onPrevious, widthDp = 44, heightDp = 40, fontSizeSp = 18)
        Box(
            modifier = Modifier
                .width(countryWidthDp.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(theme.hudFill)
                .border(2.dp, theme.hudBorder.copy(alpha = 0.70f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = country,
                color = theme.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
        }
        MenuButton(">", LeaderboardBlue, onNext, widthDp = 44, heightDp = 40, fontSizeSp = 18)
    }
}

@Composable
private fun FeedbackBanner(text: String, kind: FeedbackKind) {
    val background = when (kind) {
        FeedbackKind.Correct -> CorrectGreen
        FeedbackKind.Wrong -> WrongRose
        FeedbackKind.LevelUp -> BonusGold
        FeedbackKind.Unlock -> FriendPurple
        FeedbackKind.Shield -> ShieldBlue
        FeedbackKind.None -> Color.Transparent
    }
    val foreground = if (kind == FeedbackKind.LevelUp) DeepNavy else SoftWhite
    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .padding(horizontal = 24.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color, widthDp: Int = 112) {
    val theme = LocalOrbitTheme.current
    ClaySurface(
        color = color,
        shape = RoundedCornerShape(18.dp),
        borderWidthDp = 3,
        borderColor = theme.hudBorder.copy(alpha = 0.78f),
        modifier = Modifier
            .width(widthDp.dp)
            .height(54.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Text(label, color = SoftWhite.copy(alpha = 0.78f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = SoftWhite, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun LeaderboardRows(entries: List<ScoreEntry>, compact: Boolean = false) {
    Column(
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (entries.isEmpty()) {
            Text(
                text = "No scores yet. Be the first memory champion!",
                color = SoftWhite,
                fontSize = if (compact) 14.sp else 17.sp,
                textAlign = TextAlign.Center,
            )
        } else {
            entries.take(if (compact) 3 else 5).forEachIndexed { index, entry ->
                Text(
                    text = "${index + 1}. ${entry.name}  •  ${entry.score} pts  •  level ${entry.level}",
                    color = SoftWhite,
                    fontSize = if (compact) 14.sp else 18.sp,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ThemeTileEmblem(index: Int, heightDp: Int) {
    val theme = LocalOrbitTheme.current
    val emblemSize = if (heightDp < 50) 14 else if (heightDp < 70) 20 else 28
    Canvas(modifier = Modifier.size(emblemSize.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val ink = Color.Black.copy(alpha = 0.30f)
        val light = Color.White.copy(alpha = 0.46f)

        fun bolt(color: Color) {
            val path = Path().apply {
                moveTo(cx + w * 0.08f, h * 0.04f)
                lineTo(cx - w * 0.17f, h * 0.52f)
                lineTo(cx - w * 0.01f, h * 0.52f)
                lineTo(cx - w * 0.10f, h * 0.96f)
                lineTo(cx + w * 0.20f, h * 0.41f)
                lineTo(cx + w * 0.03f, h * 0.41f)
                close()
            }
            drawPath(path, color)
        }

        fun diamond(color: Color) {
            val path = Path().apply {
                moveTo(cx, h * 0.08f)
                lineTo(w * 0.88f, cy)
                lineTo(cx, h * 0.92f)
                lineTo(w * 0.12f, cy)
                close()
            }
            drawPath(path, color)
        }

        fun crown(color: Color) {
            val path = Path().apply {
                moveTo(w * 0.16f, h * 0.76f)
                lineTo(w * 0.20f, h * 0.35f)
                lineTo(w * 0.39f, h * 0.58f)
                lineTo(cx, h * 0.22f)
                lineTo(w * 0.61f, h * 0.58f)
                lineTo(w * 0.80f, h * 0.35f)
                lineTo(w * 0.84f, h * 0.76f)
                close()
            }
            drawPath(path, color)
        }

        fun flame(color: Color) {
            val path = Path().apply {
                moveTo(cx, h * 0.06f)
                cubicTo(w * 0.76f, h * 0.30f, w * 0.77f, h * 0.58f, cx, h * 0.94f)
                cubicTo(w * 0.20f, h * 0.62f, w * 0.29f, h * 0.34f, cx, h * 0.06f)
                close()
            }
            drawPath(path, color)
        }

        fun leaf(color: Color) {
            val path = Path().apply {
                moveTo(w * 0.18f, h * 0.76f)
                cubicTo(w * 0.16f, h * 0.30f, w * 0.50f, h * 0.08f, w * 0.86f, h * 0.15f)
                cubicTo(w * 0.82f, h * 0.61f, w * 0.52f, h * 0.84f, w * 0.18f, h * 0.76f)
                close()
            }
            drawPath(path, color)
            drawLine(ink, Offset(w * 0.24f, h * 0.72f), Offset(w * 0.76f, h * 0.24f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
        }

        fun snowflake(color: Color) {
            for (arm in 0 until 6) {
                val angle = Math.toRadians((arm * 60).toDouble())
                val dx = (kotlin.math.cos(angle) * w * 0.34f).toFloat()
                val dy = (kotlin.math.sin(angle) * h * 0.34f).toFloat()
                drawLine(color, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
            }
        }

        fun halo(color: Color) {
            drawCircle(color, radius = w * 0.31f, center = Offset(cx, cy), style = Stroke(width = w * 0.09f))
        }

        fun sparkle(color: Color) {
            diamond(color)
            drawLine(color, Offset(cx, h * 0.02f), Offset(cx, h * 0.98f), strokeWidth = w * 0.025f)
            drawLine(color, Offset(w * 0.02f, cy), Offset(w * 0.98f, cy), strokeWidth = w * 0.025f)
        }

        fun consoleMark(color: Color) {
            drawCircle(color, radius = w * 0.28f, center = Offset(cx, cy), style = Stroke(width = w * 0.045f))
            drawLine(color, Offset(cx, h * 0.08f), Offset(cx, h * 0.28f), strokeWidth = w * 0.04f)
            drawLine(color, Offset(cx, h * 0.72f), Offset(cx, h * 0.92f), strokeWidth = w * 0.04f)
            drawLine(color, Offset(w * 0.08f, cy), Offset(w * 0.28f, cy), strokeWidth = w * 0.04f)
            drawLine(color, Offset(w * 0.72f, cy), Offset(w * 0.92f, cy), strokeWidth = w * 0.04f)
        }

        when (theme.motif) {
            OrbitMotif.Skull -> when (index % 6) {
                0 -> bolt(light)
                1 -> consoleMark(light)
                2 -> diamond(light)
                3 -> {
                    drawLine(light, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                    drawLine(light, Offset(w * 0.80f, h * 0.20f), Offset(w * 0.20f, h * 0.80f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                }
                4 -> crown(light)
                else -> flame(light)
            }
            OrbitMotif.Synthwave -> when (index % 5) {
                0 -> sparkle(light)
                1 -> {
                    drawLine(light, Offset(w * 0.25f, h * 0.25f), Offset(w * 0.62f, cy), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                    drawLine(light, Offset(w * 0.62f, cy), Offset(w * 0.25f, h * 0.75f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                }
                2 -> diamond(light)
                3 -> {
                    drawCircle(light, radius = w * 0.13f, center = Offset(cx, h * 0.30f))
                    drawLine(light, Offset(cx, h * 0.45f), Offset(cx, h * 0.78f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                }
                else -> bolt(light)
            }
            OrbitMotif.Grove -> leaf(light)
            OrbitMotif.Angelic -> when (index % 3) {
                0 -> halo(light)
                1 -> leaf(light)
                else -> sparkle(light)
            }
            OrbitMotif.Demonic -> when (index % 3) {
                0 -> flame(light)
                1 -> {
                    drawLine(light, Offset(w * 0.25f, h * 0.80f), Offset(w * 0.28f, h * 0.18f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                    drawLine(light, Offset(w * 0.75f, h * 0.80f), Offset(w * 0.72f, h * 0.18f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                }
                else -> bolt(light)
            }
            OrbitMotif.Ice -> when (index % 3) {
                0 -> snowflake(light)
                1 -> diamond(light)
                else -> sparkle(light)
            }
            OrbitMotif.Console -> consoleMark(light)
            OrbitMotif.Split -> if (index % 2 == 0) halo(light) else flame(light)
            OrbitMotif.Minimal -> drawCircle(light, radius = w * 0.09f, center = Offset(cx, cy))
        }
    }
}

@Composable
private fun OrbitTileButton(
    index: Int,
    widthDp: Int,
    heightDp: Int,
    activeTile: Int,
    activeStep: Int,
    tapFlashTile: Int,
    tapFlashKind: FeedbackKind,
    expansionMilestone: Int,
    expansionProgress: Float,
    interactive: Boolean = true,
    onTap: (Int) -> Unit,
) {
    val isActive = activeTile == index
    val isTapFlash = tapFlashTile == index
    val tileColor = when {
        isTapFlash && tapFlashKind == FeedbackKind.Correct -> Color(0xFFFFE66D)
        isTapFlash && tapFlashKind == FeedbackKind.Wrong -> WrongRose
        isActive && activeStep % 3 == 0 -> BonusGold
        isActive -> TargetCoral
        else -> TilePalette[index % TilePalette.size]
    }
    val tileTextColor = when {
        isTapFlash && tapFlashKind == FeedbackKind.Correct -> DeepNavy
        isActive && activeStep % 3 == 0 -> DeepNavy
        else -> SoftWhite
    }
    val popScale = tilePopScale(index, expansionMilestone, expansionProgress)
    val radius = if (heightDp < 70) 22.dp else 26.dp
    ClaySurface(
        color = tileColor,
        enabled = interactive,
        shape = RoundedCornerShape(radius),
        borderWidthDp = when {
            isTapFlash -> 5
            isActive -> 4
            else -> 2
        },
        borderColor = when {
            isTapFlash -> Color.White.copy(alpha = 0.92f)
            isActive -> Color.White.copy(alpha = 0.72f)
            else -> Color.White.copy(alpha = 0.38f)
        },
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .scale(popScale)
            .semantics { contentDescription = "Pattern tile ${index + 1}" },
        onClick = { onTap(index) },
    ) {
        if (!isActive && !isTapFlash) {
            ThemeTileEmblem(index = index, heightDp = heightDp)
        }
        Text(
            text = when {
                isTapFlash && tapFlashKind == FeedbackKind.Correct -> "YES"
                isTapFlash && tapFlashKind == FeedbackKind.Wrong -> "TRY"
                isActive -> activeStep.toString()
                else -> ""
            },
            color = tileTextColor,
            fontSize = when {
                heightDp < 50 -> if (isActive || isTapFlash) 14.sp else 10.sp
                heightDp < 70 -> if (isActive || isTapFlash) 19.sp else 14.sp
                else -> if (isActive || isTapFlash) 25.sp else 18.sp
            },
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
    }
}


@Composable
private fun OrbitalPatternLayout(
    level: Int,
    activeTile: Int,
    activeStep: Int,
    tapFlashTile: Int,
    tapFlashKind: FeedbackKind,
    expansionMilestone: Int,
    expansionProgress: Float,
    forceCompact: Boolean = false,
    dualBoard: Boolean = false,
    capNineTiles: Boolean = false,
    interactive: Boolean = true,
    onTap: (Int) -> Unit,
) {
    val tileCount = if (capNineTiles) 9 else tileCountForLevel(level)
    val compact = dualBoard || forceCompact || tileCount > 21
    val wideOpeningBoard = !dualBoard && !forceCompact && tileCount <= 9
    val coreWidth = if (dualBoard) 78 else if (forceCompact) 118 else if (wideOpeningBoard) 190 else if (compact) 132 else 142
    val coreHeight = if (dualBoard) 44 else if (forceCompact) 68 else if (wideOpeningBoard) 84 else if (compact) 74 else 80
    val innerSideWidth = if (dualBoard) 38 else if (forceCompact) 56 else if (compact) 66 else 76
    val innerSideHeight = if (dualBoard) 42 else if (forceCompact) 62 else if (compact) 70 else 76
    val innerHorizontalWidth = if (dualBoard) 68 else if (forceCompact) 102 else if (compact) 118 else 132
    val innerHorizontalHeight = if (dualBoard) 26 else if (forceCompact) 44 else if (compact) 50 else 56
    val outerSideWidth = if (dualBoard) 26 else if (forceCompact) 40 else 48
    val outerSideHeight = if (dualBoard) 34 else if (forceCompact) 54 else 62
    val outerHorizontalWidth = if (dualBoard) 54 else if (forceCompact) 82 else 96
    val outerHorizontalHeight = if (dualBoard) 20 else if (forceCompact) 32 else 36

    @Composable
    fun tile(index: Int, widthDp: Int, heightDp: Int) {
        OrbitTileButton(
            index = index,
            widthDp = widthDp,
            heightDp = heightDp,
            activeTile = activeTile,
            activeStep = activeStep,
            tapFlashTile = tapFlashTile,
            tapFlashKind = tapFlashKind,
            expansionMilestone = expansionMilestone,
            expansionProgress = expansionProgress,
            interactive = interactive,
            onTap = onTap,
        )
    }

    val theme = LocalOrbitTheme.current
    val trayShape = RoundedCornerShape(theme.trayCornerDp.dp)
    Box(
        modifier = Modifier
            .clip(trayShape)
            .background(Brush.verticalGradient(theme.trayColors))
            .border(10.dp, Brush.linearGradient(theme.frameColors), trayShape)
            .padding(horizontal = if (dualBoard) 8.dp else 14.dp, vertical = if (dualBoard) 7.dp else 12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        ) {
            if (tileCount >= 30) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                tile(27, outerHorizontalWidth, outerHorizontalHeight)
                tile(28, outerHorizontalWidth, outerHorizontalHeight)
                tile(29, outerHorizontalWidth, outerHorizontalHeight)
            }
        }
        if (tileCount >= 18) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tile(15, innerHorizontalWidth, innerHorizontalHeight)
                tile(16, innerHorizontalWidth, innerHorizontalHeight)
                tile(17, innerHorizontalWidth, innerHorizontalHeight)
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tileCount >= 24) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tile(21, outerSideWidth, outerSideHeight)
                    tile(22, outerSideWidth, outerSideHeight)
                    tile(23, outerSideWidth, outerSideHeight)
                }
            }
            if (tileCount >= 12) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                    tile(9, innerSideWidth, innerSideHeight)
                    tile(10, innerSideWidth, innerSideHeight)
                    tile(11, innerSideWidth, innerSideHeight)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                repeat(3) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                        repeat(3) { column ->
                            tile(row * 3 + column, coreWidth, coreHeight)
                        }
                    }
                }
            }
            if (tileCount >= 15) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                    tile(12, innerSideWidth, innerSideHeight)
                    tile(13, innerSideWidth, innerSideHeight)
                    tile(14, innerSideWidth, innerSideHeight)
                }
            }
            if (tileCount >= 27) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tile(24, outerSideWidth, outerSideHeight)
                    tile(25, outerSideWidth, outerSideHeight)
                    tile(26, outerSideWidth, outerSideHeight)
                }
            }
        }
        if (tileCount >= 21) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tile(18, innerHorizontalWidth, innerHorizontalHeight)
                tile(19, innerHorizontalWidth, innerHorizontalHeight)
                tile(20, innerHorizontalWidth, innerHorizontalHeight)
            }
        }
            if (tileCount >= 33) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    tile(30, outerHorizontalWidth, outerHorizontalHeight)
                    tile(31, outerHorizontalWidth, outerHorizontalHeight)
                    tile(32, outerHorizontalWidth, outerHorizontalHeight)
                }
            }
        }
    }
}



@Composable
private fun OpponentSidePanel(
    opponentName: String,
    opponentCountry: String,
    opponentThemeName: String,
    opponentAccent: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .width(210.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(opponentAccent.copy(alpha = 0.30f), DeepNavy.copy(alpha = 0.58f))))
            .border(4.dp, opponentAccent.copy(alpha = 0.78f), RoundedCornerShape(28.dp))
            .padding(14.dp),
    ) {
        Text(
            text = "OPPONENT",
            color = SoftWhite.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(CircleShape)
                .background(FriendPurple)
                .border(4.dp, BonusGold, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = opponentName.take(1).uppercase(),
                color = SoftWhite,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Text(
            text = opponentName,
            color = SoftWhite,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = opponentCountry,
            color = BonusGold,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Theme: $opponentThemeName",
            color = opponentAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Status: READY",
            color = CorrectGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = "Shield: 1",
            color = ShieldBlue,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DuelPlayerPanel(player: DuelPlayerUi) {
    val borderColor = if (player.active) BonusGold else Color.White.copy(alpha = 0.28f)
    val statusColor = when {
        player.status == "PLAYING" -> CorrectGreen
        player.status == "DONE" -> BonusGold
        else -> SoftWhite.copy(alpha = 0.78f)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(116.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(DeepNavy.copy(alpha = if (player.active) 0.52f else 0.34f))
            .border(3.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(8.dp),
    ) {
        Text(
            text = if (player.active) "ACTIVE" else "PLAYER",
            color = SoftWhite.copy(alpha = 0.70f),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (player.active) FriendPurple else LeaderboardBlue)
                .border(3.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = player.name.take(1).uppercase(),
                color = SoftWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Text(
            text = player.name,
            color = SoftWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = player.country,
            color = BonusGold,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = player.status,
            color = statusColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = "Score ${player.score}",
            color = SoftWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Level ${player.level}",
            color = SoftWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Shield ${player.shieldText}",
            color = ShieldBlue,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun MatchLobbyContent(
    playerOne: String,
    playerTwo: String,
    opponentCountry: String,
    opponentThemeName: String,
    opponentAccent: Color,
    showOpponentPanel: Boolean,
    onStart: () -> Unit,
) {
    val explanation = "Both players start together with the same clock rules, one Focus Shield each, and independently randomized patterns."
    if (showOpponentPanel) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(13.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "Local match found!",
                    color = SoftWhite,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "$playerOne  VS  $playerTwo",
                    color = BonusGold,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = explanation,
                    color = SoftWhite,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(390.dp),
                )
                MenuButton("Start synchronized duel", FriendPurple, onStart, widthDp = 330, heightDp = 66, fontSizeSp = 20)
            }
            OpponentSidePanel(playerTwo, opponentCountry, opponentThemeName, opponentAccent)
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Text(
                text = "Local match found!",
                color = SoftWhite,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "$playerOne  VS  $playerTwo",
                color = BonusGold,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Opponent status: $playerTwo from $opponentCountry is ready with 1 shield.",
                color = CorrectGreen,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = explanation,
                color = SoftWhite,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(590.dp),
            )
            MenuButton("Start synchronized duel", FriendPurple, onStart, widthDp = 360, heightDp = 70, fontSizeSp = 22)
        }
    }
}

@Composable
private fun HomeContent(
    soloName: String,
    playerCountry: String,
    playerIdentity: String,
    playerTheme: String,
    onNameChange: (String) -> Unit,
    onPreviousCountry: () -> Unit,
    onNextCountry: () -> Unit,
    onPreviousIdentity: () -> Unit,
    onNextIdentity: () -> Unit,
    onPreviousTheme: () -> Unit,
    onNextTheme: () -> Unit,
    onStartSolo: () -> Unit,
    onFindMatch: () -> Unit,
    onPlayWithFriend: () -> Unit,
    onExit: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextField(
            value = soloName,
            onValueChange = onNameChange,
            modifier = Modifier
                .width(540.dp)
                .semantics { contentDescription = "Player name" },
            placeholder = { Text("Enter username") },
            supportingText = { Text("Your username and country appear in local matches.", color = SoftWhite) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onStartSolo() }),
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = Color(0xFFEAF8FF),
                focusedColor = Color.White,
                textColor = DeepNavy,
                placeholderColor = Color(0xFF526987),
            ),
        )
        CountrySelector(
            label = "Country",
            country = playerCountry,
            onPrevious = onPreviousCountry,
            onNext = onNextCountry,
            countryWidthDp = 250,
        )
        CountrySelector(
            label = "Identity",
            country = playerIdentity,
            onPrevious = onPreviousIdentity,
            onNext = onNextIdentity,
            countryWidthDp = 250,
        )
        CountrySelector(
            label = "Theme",
            country = playerTheme,
            onPrevious = onPreviousTheme,
            onNext = onNextTheme,
            countryWidthDp = 250,
        )
        MenuButton("Start solo memory run", StartMint, onStartSolo, widthDp = 460, heightDp = 66, fontSizeSp = 23)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MenuButton("Find match", FriendPurple, onFindMatch, widthDp = 220, heightDp = 56, fontSizeSp = 18)
            MenuButton("Play with friend", LeaderboardBlue, onPlayWithFriend, widthDp = 240, heightDp = 56, fontSizeSp = 18)
        }
        MenuButton("Exit", WrongRose, onExit, widthDp = 170, heightDp = 48, fontSizeSp = 17)
        Text(
            text = "Memorize the color order, beat the clock, and expand your orbit. Tiles unlock through level 30; after that, only the pattern length keeps growing.",
            color = SoftWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(590.dp),
        )
    }
}

@Composable
private fun TimerClock(
    remainingMs: Long,
    totalMs: Long,
    active: Boolean,
) {
    val ratio = if (totalMs > 0L) remainingMs.toFloat() / totalMs.toFloat() else 0f
    val ringColor = when {
        !active -> SoftWhite.copy(alpha = 0.55f)
        ratio <= 0.22f -> WrongRose
        ratio <= 0.45f -> BonusGold
        else -> CorrectGreen
    }
    val theme = LocalOrbitTheme.current
    Box(
        modifier = Modifier.size(94.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(94.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(theme.timerBezelColors))
                .border(2.dp, theme.accent.copy(alpha = 0.72f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(theme.hudFill)
                .border(6.dp, ringColor, CircleShape),
        )
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent))),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "TIME",
                color = theme.textSecondary.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = clockText(remainingMs, active),
                color = theme.textPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}



@Composable
private fun DuelBoardColumn(
    player: DuelPlayerUi,
    boardLevel: Int,
    activeTile: Int,
    activeStep: Int,
    tapFlashTile: Int,
    tapFlashKind: FeedbackKind,
    expansionMilestone: Int,
    expansionProgress: Float,
    interactive: Boolean,
    onTap: (Int) -> Unit,
) {
    val borderColor = if (interactive) StartMint else Color.White.copy(alpha = 0.25f)
    val borderWidth = if (interactive) 5.dp else 2.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .width(398.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(DeepNavy.copy(alpha = if (interactive) 0.47f else 0.24f))
            .border(borderWidth, borderColor, RoundedCornerShape(24.dp))
            .padding(8.dp),
    ) {
        Text(
            text = if (interactive) "YOUR BOARD - TAP HERE" else "OPPONENT BOARD - WATCH",
            color = if (interactive) StartMint else SoftWhite.copy(alpha = 0.68f),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (interactive) FriendPurple else LeaderboardBlue)
                    .border(2.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = player.name.take(1).uppercase(),
                    color = SoftWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    color = SoftWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = player.country,
                    color = BonusGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = player.status,
                color = if (player.status == "PLAYING") CorrectGreen else SoftWhite.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatChip("SCORE", player.score.toString(), FriendPurple, widthDp = 104)
            StatChip("LEVEL", player.level.toString(), StartMint, widthDp = 94)
            StatChip("SHIELD", player.shieldText, ShieldBlue, widthDp = 112)
        }
        OrbitalPatternLayout(
            level = boardLevel,
            activeTile = activeTile,
            activeStep = activeStep,
            tapFlashTile = tapFlashTile,
            tapFlashKind = tapFlashKind,
            expansionMilestone = expansionMilestone,
            expansionProgress = expansionProgress,
            dualBoard = true,
            capNineTiles = true,
            interactive = interactive,
            onTap = onTap,
        )
    }
}

@Composable
private fun GameplayContent(
    playerName: String,
    score: Int,
    level: Int,
    stepText: String,
    focusShieldAvailable: Boolean,
    inputTimeRemainingMs: Long,
    inputTimeLimitMs: Long,
    activeTile: Int,
    activeStep: Int,
    tapFlashTile: Int,
    tapFlashKind: FeedbackKind,
    expansionMilestone: Int,
    expansionProgress: Float,
    phase: GamePhase,
    duelPlayerLeft: DuelPlayerUi?,
    duelPlayerRight: DuelPlayerUi?,
    opponentActiveTile: Int,
    opponentActiveStep: Int,
    onTap: (Int) -> Unit,
) {
    val hasDuelPanels = duelPlayerLeft != null && duelPlayerRight != null
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (hasDuelPanels) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                DuelBoardColumn(
                    player = duelPlayerLeft!!,
                    boardLevel = duelPlayerLeft.level,
                    activeTile = opponentActiveTile,
                    activeStep = opponentActiveStep,
                    tapFlashTile = -1,
                    tapFlashKind = FeedbackKind.None,
                    expansionMilestone = 0,
                    expansionProgress = 1f,
                    interactive = false,
                    onTap = {},
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.width(84.dp),
                ) {
                    Text(
                        text = "LIVE",
                        color = CorrectGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "VS",
                        color = BonusGold,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    TimerClock(
                        remainingMs = inputTimeRemainingMs,
                        totalMs = inputTimeLimitMs,
                        active = phase == GamePhase.Input,
                    )
                    Text(
                        text = stepText,
                        color = SoftWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                }
                DuelBoardColumn(
                    player = duelPlayerRight!!,
                    boardLevel = level,
                    activeTile = activeTile,
                    activeStep = activeStep,
                    tapFlashTile = tapFlashTile,
                    tapFlashKind = tapFlashKind,
                    expansionMilestone = expansionMilestone,
                    expansionProgress = expansionProgress,
                    interactive = true,
                    onTap = onTap,
                )
            }
        } else {
            TimerClock(
                remainingMs = inputTimeRemainingMs,
                totalMs = inputTimeLimitMs,
                active = phase == GamePhase.Input,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip("PLAYER", playerName, LeaderboardBlue, widthDp = 118)
                StatChip("SCORE", score.toString(), FriendPurple, widthDp = 96)
                StatChip("LEVEL", level.toString(), StartMint, widthDp = 90)
                StatChip("STEP", stepText, TargetCoral, widthDp = 90)
                StatChip("SHIELD", if (focusShieldAvailable) "READY" else "USED", ShieldBlue, widthDp = 100)
            }
            OrbitalPatternLayout(
                level = level,
                activeTile = activeTile,
                activeStep = activeStep,
                tapFlashTile = tapFlashTile,
                tapFlashKind = tapFlashKind,
                expansionMilestone = expansionMilestone,
                expansionProgress = expansionProgress,
                onTap = onTap,
            )
        }
        Text(
            text = if (hasDuelPanels) {
                if (phase == GamePhase.Showing) "Watch your highlighted board on the right." else "Tap only your highlighted right board before the clock runs out."
            } else if (phase == GamePhase.Showing) "Watch the numbered color order." else "Beat the clock and tap the same order from memory.",
            color = SoftWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val showOpponentSidePanel = configuration.screenWidthDp >= 700
    val prefs = remember { context.getSharedPreferences("orbittap_scores", Context.MODE_PRIVATE) }
    val soundPool = remember { SoundPool.Builder().setMaxStreams(5).build() }
    val correctSoundId = remember { soundPool.load(context, R.raw.correct, 1) }
    val wrongSoundId = remember { soundPool.load(context, R.raw.wrong, 1) }
    val levelUpSoundId = remember { soundPool.load(context, R.raw.levelup, 1) }
    val unlockSoundId = remember { soundPool.load(context, R.raw.unlock, 1) }

    var soloName by remember { mutableStateOf(prefs.getString("player_name", "").orEmpty()) }
    var playerCountryIndex by remember { mutableStateOf(prefs.getInt("player_country_index", 0).coerceIn(0, CountryOptions.lastIndex)) }
    var playerIdentityIndex by remember {
        mutableStateOf(
            prefs.getInt("player_identity_index", PlayerIdentity.PreferNotToSay.ordinal)
                .coerceIn(0, PlayerIdentity.values().lastIndex),
        )
    }
    var themeOverride by remember { mutableStateOf(prefs.getBoolean("player_theme_override", false)) }
    var selectedThemeIndex by remember {
        mutableStateOf(prefs.getInt("player_theme_index", OrbitThemes.recommendedIndex(PlayerIdentity.values()[playerIdentityIndex])).coerceIn(0, OrbitThemes.all.lastIndex))
    }
    var opponentThemeIndex by remember { mutableStateOf(Random.nextInt(OrbitThemes.all.size)) }
    var friendCountryIndex by remember { mutableStateOf(0) }
    var directoryPlayers by remember { mutableStateOf(decodePlayerDirectory(prefs.getString("player_directory", "")).ifEmpty { defaultPlayerDirectory() }) }
    var addFriendName by remember { mutableStateOf("") }
    var friendPage by remember { mutableStateOf(0) }
    var countryFilterIndex by remember { mutableStateOf(0) }
    var sortModeIndex by remember { mutableStateOf(0) }
    var friendOneName by remember { mutableStateOf("") }
    var friendTwoName by remember { mutableStateOf("") }
    var playerName by remember { mutableStateOf("Player") }
    var playMode by remember { mutableStateOf(PlayMode.Solo) }
    var leaderboard by remember { mutableStateOf(decodeLeaderboard(prefs.getString("leaderboard", ""))) }
    var bestScore by remember { mutableStateOf(prefs.getInt("best_score", 0)) }
    var bestLevel by remember { mutableStateOf(prefs.getInt("best_level", 0)) }
    var phase by remember { mutableStateOf(GamePhase.Home) }
    var score by remember { mutableStateOf(0) }
    var level by remember { mutableStateOf(1) }
    var sequence by remember { mutableStateOf(listOf<Int>()) }
    var inputProgress by remember { mutableStateOf(0) }
    var correctStreak by remember { mutableStateOf(0) }
    var focusShieldAvailable by remember { mutableStateOf(true) }
    var inputTimeRemainingMs by remember { mutableStateOf(0L) }
    var inputTimeLimitMsState by remember { mutableStateOf(inputTimeLimitMs(1)) }
    var activeTile by remember { mutableStateOf(-1) }
    var activeStep by remember { mutableStateOf(0) }
    var statusText by remember { mutableStateOf("Choose a mode and train your memory powers.") }
    var feedbackText by remember { mutableStateOf("") }
    var feedbackKind by remember { mutableStateOf(FeedbackKind.None) }
    var feedbackVersion by remember { mutableStateOf(0) }
    var tapFlashTile by remember { mutableStateOf(-1) }
    var tapFlashKind by remember { mutableStateOf(FeedbackKind.None) }
    var tapFlashVersion by remember { mutableStateOf(0) }
    var expansionMilestone by remember { mutableStateOf(0) }
    var expansionProgress by remember { mutableStateOf(1f) }
    var expansionVersion by remember { mutableStateOf(0) }
    var friendOneScore by remember { mutableStateOf(0) }
    var friendOneLevel by remember { mutableStateOf(1) }
    var friendTwoScore by remember { mutableStateOf(0) }
    var friendTwoLevel by remember { mutableStateOf(1) }
    var friendOneShieldUsed by remember { mutableStateOf(false) }
    var friendTwoShieldUsed by remember { mutableStateOf(false) }
    var opponentSimScore by remember { mutableStateOf(0) }
    var opponentSimLevel by remember { mutableStateOf(1) }
    var opponentSimActiveTile by remember { mutableStateOf(-1) }
    var opponentSimActiveStep by remember { mutableStateOf(0) }
    var opponentSimShieldAvailable by remember { mutableStateOf(true) }
    var opponentSimFinished by remember { mutableStateOf(false) }
    var opponentSimTargetLevel by remember { mutableStateOf(8) }
    var opponentSimLevelElapsedMs by remember { mutableStateOf(0L) }
    var opponentSimVersion by remember { mutableStateOf(0) }
    var duelWinnerName by remember { mutableStateOf("") }
    var duelEndReason by remember { mutableStateOf("") }

    val ownedEntities = remember { arrayOfNulls<Entity>(1) }
    DisposableEffect(Unit) {
        onDispose {
            ownedEntities[0]?.destroy()
            ownedEntities[0] = null
            soundPool.release()
        }
    }

    fun playFeedbackSound(kind: FeedbackKind) {
        val soundId = when (kind) {
            FeedbackKind.Correct -> correctSoundId
            FeedbackKind.Wrong -> wrongSoundId
            FeedbackKind.LevelUp -> levelUpSoundId
            FeedbackKind.Unlock -> unlockSoundId
            FeedbackKind.Shield -> wrongSoundId
            FeedbackKind.None -> 0
        }
        if (soundId != 0) {
            soundPool.play(soundId, 0.82f, 0.82f, 1, 0, 1f)
        }
    }

    fun notifyFeedback(kind: FeedbackKind, text: String) {
        feedbackKind = kind
        feedbackText = text
        feedbackVersion += 1
        playFeedbackSound(kind)
    }

    fun clearFeedback() {
        feedbackKind = FeedbackKind.None
        feedbackText = ""
    }

    fun flashTile(index: Int, kind: FeedbackKind) {
        tapFlashTile = index
        tapFlashKind = kind
        tapFlashVersion += 1
    }

    fun startRun(name: String, mode: PlayMode) {
        val cleaned = cleanPlayerName(name).ifEmpty { "Player" }
        playerName = cleaned
        playMode = mode
        score = 0
        level = 1
        sequence = randomPattern(1, if (mode == PlayMode.Solo) tileCountForLevel(1) else 9, sequence.firstOrNull() ?: -1)
        inputProgress = 0
        correctStreak = 0
        focusShieldAvailable = true
        activeTile = -1
        activeStep = 0
        expansionMilestone = 0
        expansionProgress = 1f
        inputTimeRemainingMs = 0L
        inputTimeLimitMsState = inputTimeLimitMs(1)
        clearFeedback()
        phase = GamePhase.Ready
        statusText = "Ready, $cleaned? Press Start when you are ready."
    }

    fun beginPatternPlayback() {
        if (phase != GamePhase.Ready) return
        activeTile = -1
        activeStep = 0
        inputTimeRemainingMs = 0L
        clearFeedback()
        phase = GamePhase.Showing
        statusText = "Level $level. Watch carefully: the pattern is about to shine."
    }

    fun startFriendMatch() {
        friendOneScore = 0
        friendOneLevel = 1
        friendTwoScore = 0
        friendTwoLevel = 1
        friendOneShieldUsed = false
        friendTwoShieldUsed = false
        opponentSimScore = 0
        opponentSimLevel = 1
        opponentSimActiveTile = -1
        opponentSimActiveStep = 0
        opponentSimShieldAvailable = true
        opponentSimFinished = false
        opponentSimTargetLevel = randomSimulatedOpponentTargetLevel()
        opponentSimLevelElapsedMs = 0L
        opponentSimVersion += 1
        duelWinnerName = ""
        duelEndReason = ""
        startRun(friendOneName.ifEmpty { "Player 1" }, PlayMode.FriendOne)
    }

    fun saveGameOver() {
        if (score > 0) {
            val entry = ScoreEntry(playerName.ifEmpty { "Player" }, score, level)
            leaderboard = withNewScore(leaderboard, entry)
            prefs.edit().putString("leaderboard", encodeLeaderboard(leaderboard)).apply()
        }
        if (score > bestScore || level > bestLevel) {
            bestScore = maxOf(bestScore, score)
            bestLevel = maxOf(bestLevel, level)
            prefs.edit()
                .putInt("best_score", bestScore)
                .putInt("best_level", bestLevel)
                .apply()
        }
    }

    fun completeSimultaneousDuel(winnerName: String, reason: String) {
        if (phase == GamePhase.FriendResult) return
        friendOneShieldUsed = !focusShieldAvailable
        friendOneScore = score
        friendOneLevel = level
        friendTwoShieldUsed = !opponentSimShieldAvailable
        friendTwoScore = opponentSimScore
        friendTwoLevel = opponentSimLevel
        duelWinnerName = winnerName
        duelEndReason = reason
        activeTile = -1
        activeStep = 0
        opponentSimActiveTile = -1
        inputTimeRemainingMs = 0L
        phase = GamePhase.FriendResult
        statusText = reason
    }

    fun finishRun() {
        saveGameOver()
        activeTile = -1
        activeStep = 0
        when (playMode) {
            PlayMode.Solo -> {
                phase = GamePhase.GameOver
                statusText = "Great run, $playerName! You scored $score and reached level $level."
            }
            PlayMode.FriendOne, PlayMode.FriendTwo -> {
                val opponentName = cleanPlayerName(friendTwoName).ifEmpty { "Player 2" }
                completeSimultaneousDuel(
                    opponentName,
                    "$opponentName wins the live memory duel. $playerName was eliminated at level $level.",
                )
            }
        }
    }

    fun advanceLevel() {
        val completedLevel = level
        val completionBonus = completedLevel * 10
        score += completionBonus
        val previousFirst = sequence.firstOrNull() ?: -1
        val oldTileCount = if (playMode == PlayMode.Solo) tileCountForLevel(completedLevel) else 9
        level += 1
        val newTileCount = if (playMode == PlayMode.Solo) tileCountForLevel(level) else 9
        sequence = randomPattern(level, newTileCount, previousFirst)
        inputProgress = 0
        activeTile = -1
        activeStep = 0
        inputTimeRemainingMs = 0L
        inputTimeLimitMsState = inputTimeLimitMs(level)
        phase = GamePhase.Showing
        if (newTileCount > oldTileCount) {
            expansionMilestone = level
            expansionProgress = 0f
            expansionVersion += 1
            statusText = "Orbit expanding! Three new memory tiles unlocked for level $level."
            notifyFeedback(FeedbackKind.Unlock, "Orbit expanding! 3 new tiles unlocked.")
        } else {
            statusText = "Pattern complete! +$completionBonus points. Level $level uses a new random pattern."
            notifyFeedback(FeedbackKind.LevelUp, LevelPraises[Random.nextInt(LevelPraises.size)])
        }
    }

    fun tapCell(index: Int) {
        if (phase != GamePhase.Input) {
            statusText = if (phase == GamePhase.Showing) "Watch first, then repeat the pattern." else "Choose a mode to play."
            return
        }
        val expected = sequence.getOrNull(inputProgress) ?: return
        if (index == expected) {
            flashTile(index, FeedbackKind.Correct)
            inputProgress += 1
            correctStreak += 1
            score += 2 + level
            if (inputProgress >= sequence.size) {
                advanceLevel()
            } else {
                statusText = "Good! $inputProgress of ${sequence.size} colors."
                notifyFeedback(FeedbackKind.Correct, CorrectPraises[Random.nextInt(CorrectPraises.size)])
            }
        } else {
            flashTile(index, FeedbackKind.Wrong)
            correctStreak = 0
            if (focusShieldAvailable) {
                focusShieldAvailable = false
                inputProgress = 0
                activeTile = -1
                activeStep = 0
                phase = GamePhase.Showing
                statusText = "Focus Shield saved you! Watch the same pattern once more."
                notifyFeedback(FeedbackKind.Shield, "Focus Shield saved you! One more chance.")
            } else {
                notifyFeedback(FeedbackKind.Wrong, WrongEncouragement[Random.nextInt(WrongEncouragement.size)])
                finishRun()
            }
        }
    }

    fun handleTimeout() {
        if (phase != GamePhase.Input) return
        correctStreak = 0
        if (focusShieldAvailable) {
            focusShieldAvailable = false
            inputProgress = 0
            activeTile = -1
            activeStep = 0
            inputTimeRemainingMs = 0L
            phase = GamePhase.Showing
            statusText = "Time ran out, but Focus Shield saved you! Watch the same pattern once more."
            notifyFeedback(FeedbackKind.Shield, "Time ran out! Focus Shield saved you.")
        } else {
            inputTimeRemainingMs = 0L
            notifyFeedback(FeedbackKind.Wrong, "Time ran out! Great effort.")
            finishRun()
        }
    }

    fun shiftPlayerCountry(delta: Int) {
        playerCountryIndex = (playerCountryIndex + delta + CountryOptions.size) % CountryOptions.size
        prefs.edit().putInt("player_country_index", playerCountryIndex).apply()
    }

    fun shiftPlayerIdentity(delta: Int) {
        playerIdentityIndex = (playerIdentityIndex + delta + PlayerIdentity.values().size) % PlayerIdentity.values().size
        prefs.edit().putInt("player_identity_index", playerIdentityIndex).apply()
    }

    fun shiftSelectedTheme(delta: Int) {
        val identity = PlayerIdentity.values()[playerIdentityIndex]
        val baseIndex = if (themeOverride) selectedThemeIndex else OrbitThemes.recommendedIndex(identity)
        selectedThemeIndex = (baseIndex + delta + OrbitThemes.all.size) % OrbitThemes.all.size
        themeOverride = true
        prefs.edit()
            .putInt("player_theme_index", selectedThemeIndex)
            .putBoolean("player_theme_override", true)
            .apply()
    }

    fun shiftFriendCountry(delta: Int) {
        friendCountryIndex = (friendCountryIndex + delta + CountryOptions.size) % CountryOptions.size
    }

    fun persistDirectory() {
        prefs.edit().putString("player_directory", encodePlayerDirectory(directoryPlayers)).apply()
    }

    fun addFriendToDirectory() {
        val cleaned = cleanPlayerName(addFriendName)
        if (cleaned.isEmpty()) {
            statusText = "Enter a friend username first."
            return
        }
        if (directoryPlayers.any { it.name.equals(cleaned, ignoreCase = true) }) {
            statusText = "$cleaned is already in the player list."
            addFriendName = ""
            return
        }
        if (directoryPlayers.size >= 15) {
            statusText = "The player list is full. Only 15 players are supported in this prototype."
            return
        }
        directoryPlayers = (directoryPlayers + PlayerDirectoryEntry(cleaned, CountryOptions[friendCountryIndex], localFriend = true)).take(15)
        persistDirectory()
        addFriendName = ""
        friendPage = 0
        statusText = "$cleaned was added to your local player list."
    }

    fun selectOpponent(opponent: PlayerDirectoryEntry) {
        friendOneName = cleanPlayerName(soloName).ifEmpty { "Player 1" }
        friendTwoName = opponent.name
        opponentThemeIndex = Random.nextInt(OrbitThemes.all.size)
        phase = GamePhase.FriendMatch
        statusText = "Local match found with ${opponent.name} from ${opponent.country}."
    }

    fun findQuickMatch() {
        val ownName = cleanPlayerName(soloName)
        val candidates = directoryPlayers.filter { !it.name.equals(ownName, ignoreCase = true) }
        val fallbackNames = listOf("Ava", "Milo", "Nina", "Kai", "Luna", "Enzo", "Maya", "Noah", "Ivy", "Leo")
        val opponent = if (candidates.isNotEmpty()) {
            candidates[Random.nextInt(candidates.size)]
        } else {
            PlayerDirectoryEntry(
                fallbackNames[Random.nextInt(fallbackNames.size)],
                CountryOptions[Random.nextInt(CountryOptions.size)],
            )
        }
        selectOpponent(opponent)
    }

    fun openFriendDirectory() {
        friendPage = 0
        phase = GamePhase.FriendDirectory
        statusText = "Add a friend by username, choose a country, or select a local opponent."
    }

    fun exitApp() {
        (context as? android.app.Activity)?.finish()
    }

    fun goHome() {
        activeTile = -1
        activeStep = 0
        inputTimeRemainingMs = 0L
        clearFeedback()
        phase = GamePhase.Home
        statusText = "Choose a mode and train your memory powers."
    }

    LaunchedEffect(feedbackVersion) {
        if (feedbackVersion > 0) {
            delay(1450)
            clearFeedback()
        }
    }

    LaunchedEffect(tapFlashVersion) {
        if (tapFlashVersion > 0) {
            delay(210)
            tapFlashTile = -1
            tapFlashKind = FeedbackKind.None
        }
    }

    LaunchedEffect(expansionVersion) {
        if (expansionVersion > 0) {
            expansionProgress = 0f
            repeat(34) { frame ->
                delay(16)
                expansionProgress = (frame + 1) / 34f
            }
            expansionProgress = 1f
        }
    }

    LaunchedEffect(phase, sequence) {
        if (phase == GamePhase.Showing && sequence.isNotEmpty()) {
            val currentLevel = level
            delay(if (expansionMilestone == currentLevel) 950 else 700)
            sequence.forEachIndexed { step, tile ->
                activeStep = step + 1
                activeTile = tile
                delay((680 - currentLevel * 24).coerceAtLeast(290).toLong())
                activeTile = -1
                delay((180 - currentLevel * 4).coerceAtLeast(110).toLong())
            }
            activeStep = 0
            inputProgress = 0
            phase = GamePhase.Input
            statusText = "Your turn! Repeat ${sequence.size} colors before the clock runs out."
        }
    }

    LaunchedEffect(phase, sequence, level) {
        if (phase == GamePhase.Input && sequence.isNotEmpty()) {
            val limitMs = inputTimeLimitMs(level)
            inputTimeLimitMsState = limitMs
            inputTimeRemainingMs = limitMs
            while (phase == GamePhase.Input && inputTimeRemainingMs > 0L) {
                delay(100)
                inputTimeRemainingMs = (inputTimeRemainingMs - 100L).coerceAtLeast(0L)
            }
            if (phase == GamePhase.Input && inputTimeRemainingMs <= 0L) {
                handleTimeout()
            }
        }
    }


    LaunchedEffect(opponentSimVersion, phase) {
        if (playMode == PlayMode.FriendOne && (phase == GamePhase.Showing || phase == GamePhase.Input) && !opponentSimFinished) {
            var flashClockMs = 0L
            while ((phase == GamePhase.Showing || phase == GamePhase.Input) && !opponentSimFinished) {
                delay(120)
                opponentSimLevelElapsedMs += 120L
                flashClockMs += 120L
                if (flashClockMs >= 340L) {
                    flashClockMs = 0L
                    opponentSimActiveTile = Random.nextInt(9)
                    opponentSimActiveStep = (opponentSimActiveStep + 1).coerceAtMost(opponentSimLevel)
                }
                if (opponentSimLevelElapsedMs >= simulatedOpponentLevelDurationMs(opponentSimLevel)) {
                    if (opponentSimLevel >= opponentSimTargetLevel) {
                        if (opponentSimShieldAvailable) {
                            opponentSimShieldAvailable = false
                            opponentSimLevelElapsedMs = 0L
                            opponentSimActiveStep = 0
                            opponentSimActiveTile = -1
                        } else {
                            opponentSimFinished = true
                            opponentSimActiveTile = -1
                            val winner = cleanPlayerName(friendOneName).ifEmpty { "Player 1" }
                            completeSimultaneousDuel(
                                winner,
                                "$winner wins the live memory duel! The opponent was eliminated at level $opponentSimLevel.",
                            )
                        }
                    } else {
                        opponentSimScore += opponentSimLevel * opponentSimLevel * 10 + opponentSimLevel * 10
                        opponentSimLevel += 1
                        opponentSimLevelElapsedMs = 0L
                        opponentSimActiveStep = 0
                        opponentSimActiveTile = -1
                    }
                }
            }
        }
    }

    val playerIdentity = PlayerIdentity.values()[playerIdentityIndex]
    val effectiveThemeIndex = if (themeOverride) selectedThemeIndex else OrbitThemes.recommendedIndex(playerIdentity)
    val currentTheme = OrbitThemes.byIndex(effectiveThemeIndex)
    val panelShape = RoundedCornerShape(currentTheme.frameCornerDp.dp)
    val gamePanelSize = panelSize(1000.dp, 800.dp)
    SpatialView(
        attachments = {
            AttachmentPanel(
                id = "orbittap-game-panel",
                size = gamePanelSize,
                alignment = AttachmentPanelComponent.Alignment.CENTER,
            ) {
                CompositionLocalProvider(LocalOrbitTheme provides currentTheme) {
                    Box(
                        modifier = Modifier
                            .size(width = 1000.dp, height = 800.dp)
                            .clip(panelShape)
                            .border(14.dp, Brush.linearGradient(currentTheme.frameColors), panelShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        OrbitThemeBackdrop(
                            theme = currentTheme,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(11.dp)
                                .border(
                                    3.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            currentTheme.frameColors[0].copy(alpha = 0.82f),
                                            currentTheme.frameColors[3].copy(alpha = 0.52f),
                                            currentTheme.frameColors[1].copy(alpha = 0.72f),
                                        ),
                                    ),
                                    RoundedCornerShape((currentTheme.frameCornerDp - 8).dp),
                                ),
                        )
                        Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 22.dp, vertical = 18.dp)
                            .padding(bottom = 64.dp),
                    ) {
                        Text(
                            text = "Orbit Tap Patterns",
                            color = currentTheme.textPrimary,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            style = PicoTheme.typography.titleLarge,
                        )
                        Text(
                            text = statusText,
                            color = currentTheme.textSecondary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            style = PicoTheme.typography.bodyMedium,
                        )
                        FeedbackBanner(feedbackText, feedbackKind)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (phase) {
                                GamePhase.Home -> HomeContent(
                                    soloName = soloName,
                                    playerCountry = CountryOptions[playerCountryIndex],
                                    playerIdentity = playerIdentity.label,
                                    playerTheme = currentTheme.displayName,
                                    onNameChange = {
                                        soloName = it.take(20)
                                        prefs.edit().putString("player_name", soloName).apply()
                                    },
                                    onPreviousCountry = { shiftPlayerCountry(-1) },
                                    onNextCountry = { shiftPlayerCountry(1) },
                                    onPreviousIdentity = { shiftPlayerIdentity(-1) },
                                    onNextIdentity = { shiftPlayerIdentity(1) },
                                    onPreviousTheme = { shiftSelectedTheme(-1) },
                                    onNextTheme = { shiftSelectedTheme(1) },
                                    onStartSolo = { startRun(soloName, PlayMode.Solo) },
                                    onFindMatch = { findQuickMatch() },
                                    onPlayWithFriend = { openFriendDirectory() },
                                    onExit = { exitApp() },
                                )


                                GamePhase.Ready -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Text(
                                            text = "Ready, $playerName?",
                                            color = SoftWhite,
                                            fontSize = 34.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = "You have one Focus Shield. The clock starts only after the pattern finishes playing.",
                                            color = SoftWhite,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(570.dp),
                                        )
                                        MenuButton("Start", StartMint, { beginPatternPlayback() }, widthDp = 250, heightDp = 72, fontSizeSp = 25)
                                        Text(
                                            text = "Only the first round uses this Start button. Later patterns continue automatically.",
                                            color = SoftWhite.copy(alpha = 0.88f),
                                            fontSize = 14.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(520.dp),
                                        )
                                    }
                                }


                                GamePhase.FriendMatch -> {
                                    val playerOne = cleanPlayerName(friendOneName).ifEmpty { "Player 1" }
                                    val playerTwo = cleanPlayerName(friendTwoName).ifEmpty { "Player 2" }
                                    val opponentCountry = directoryPlayers.firstOrNull { it.name.equals(playerTwo, ignoreCase = true) }?.country ?: "Unknown country"
                                    val opponentTheme = OrbitThemes.byIndex(opponentThemeIndex)
                                    MatchLobbyContent(
                                        playerOne = playerOne,
                                        playerTwo = playerTwo,
                                        opponentCountry = opponentCountry,
                                        opponentThemeName = opponentTheme.displayName,
                                        opponentAccent = opponentTheme.accent,
                                        showOpponentPanel = showOpponentSidePanel,
                                        onStart = { startFriendMatch() },
                                    )
                                }

                                GamePhase.Leaderboard -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Text(
                                            text = "Memory Champions",
                                            color = SoftWhite,
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        LeaderboardRows(leaderboard)
                                        Text(
                                            text = "Best run: $bestScore pts • level $bestLevel",
                                            color = SoftWhite,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }


                                GamePhase.FriendDirectory -> {
                                    val filterOptions = listOf("All countries") + CountryOptions
                                    val filteredPlayers = directoryPlayers
                                        .filter { countryFilterIndex == 0 || it.country == filterOptions[countryFilterIndex] }
                                        .let { players ->
                                            when (sortModeIndex) {
                                                1 -> players.sortedBy { it.name.lowercase() }
                                                2 -> players.sortedWith(compareBy<PlayerDirectoryEntry> { it.country }.thenBy { it.name.lowercase() })
                                                else -> players
                                            }
                                        }
                                        .take(15)
                                    val pageSize = 4
                                    val pageCount = maxOf(1, (filteredPlayers.size + pageSize - 1) / pageSize)
                                    val safePage = friendPage.coerceIn(0, pageCount - 1)
                                    val pagePlayers = filteredPlayers.drop(safePage * pageSize).take(pageSize)
                                    val sortLabels = listOf("Default", "Name", "Country")

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "Friend Players",
                                            color = SoftWhite,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            TextField(
                                                value = addFriendName,
                                                onValueChange = { addFriendName = it.take(20) },
                                                modifier = Modifier
                                                    .width(280.dp)
                                                    .semantics { contentDescription = "Friend username" },
                                                placeholder = { Text("Add friend username") },
                                                colors = TextFieldDefaults.textFieldColors(
                                                    backgroundColor = Color(0xFFEAF8FF),
                                                    focusedColor = Color.White,
                                                    textColor = DeepNavy,
                                                    placeholderColor = Color(0xFF526987),
                                                ),
                                            )
                                            MenuButton("Add", StartMint, { addFriendToDirectory() }, widthDp = 86, heightDp = 44, fontSizeSp = 15)
                                            MenuButton("Manual", LeaderboardBlue, { phase = GamePhase.FriendSetup }, widthDp = 104, heightDp = 44, fontSizeSp = 15)
                                            MenuButton("Home", WrongRose, { goHome() }, widthDp = 92, heightDp = 44, fontSizeSp = 15)
                                        }
                                        CountrySelector(
                                            label = "Friend country",
                                            country = CountryOptions[friendCountryIndex],
                                            onPrevious = { shiftFriendCountry(-1) },
                                            onNext = { shiftFriendCountry(1) },
                                            countryWidthDp = 170,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                            MenuButton(
                                                "Country: ${filterOptions[countryFilterIndex]}",
                                                FriendPurple,
                                                {
                                                    countryFilterIndex = (countryFilterIndex + 1) % filterOptions.size
                                                    friendPage = 0
                                                },
                                                widthDp = 184,
                                                heightDp = 42,
                                                fontSizeSp = 13,
                                            )
                                            MenuButton(
                                                "Sort: ${sortLabels[sortModeIndex]}",
                                                LeaderboardBlue,
                                                {
                                                    sortModeIndex = (sortModeIndex + 1) % sortLabels.size
                                                    friendPage = 0
                                                },
                                                widthDp = 142,
                                                heightDp = 42,
                                                fontSizeSp = 13,
                                            )
                                            MenuButton(
                                                "Prev",
                                                LeaderboardBlue,
                                                { friendPage = (safePage - 1 + pageCount) % pageCount },
                                                widthDp = 82,
                                                heightDp = 42,
                                                fontSizeSp = 13,
                                            )
                                            MenuButton(
                                                "Next",
                                                StartMint,
                                                { friendPage = (safePage + 1) % pageCount },
                                                widthDp = 82,
                                                heightDp = 42,
                                                fontSizeSp = 13,
                                            )
                                        }
                                        Text(
                                            text = "Showing ${pagePlayers.size} of ${filteredPlayers.size} players • page ${safePage + 1}/$pageCount • max 15",
                                            color = SoftWhite.copy(alpha = 0.86f),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (pagePlayers.isEmpty()) {
                                            Text(
                                                text = "No players match this country yet. Add a friend above.",
                                                color = SoftWhite,
                                                fontSize = 15.sp,
                                                textAlign = TextAlign.Center,
                                            )
                                        } else {
                                            pagePlayers.forEachIndexed { visibleIndex, player ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .width(650.dp)
                                                        .height(44.dp)
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .background(if (player.localFriend) StartMint.copy(alpha = 0.72f) else DeepNavy.copy(alpha = 0.34f))
                                                        .padding(horizontal = 10.dp),
                                                ) {
                                                    Text(
                                                        text = "${safePage * pageSize + visibleIndex + 1}. ${player.name}",
                                                        color = SoftWhite,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Text(
                                                        text = player.country,
                                                        color = SoftWhite.copy(alpha = 0.86f),
                                                        fontSize = 13.sp,
                                                        modifier = Modifier.width(150.dp),
                                                    )
                                                    MenuButton(
                                                        "Duel",
                                                        FriendPurple,
                                                        { selectOpponent(player) },
                                                        widthDp = 76,
                                                        heightDp = 34,
                                                        fontSizeSp = 13,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                GamePhase.FriendSetup -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "Friend Duel Setup",
                                            color = SoftWhite,
                                            fontSize = 29.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        TextField(
                                            value = friendOneName,
                                            onValueChange = { friendOneName = it.take(20) },
                                            modifier = Modifier.width(410.dp),
                                            placeholder = { Text("Player 1 name") },
                                            colors = TextFieldDefaults.textFieldColors(
                                                backgroundColor = Color(0xFFEAF8FF),
                                                focusedColor = Color.White,
                                                textColor = DeepNavy,
                                                placeholderColor = Color(0xFF526987),
                                            ),
                                        )
                                        TextField(
                                            value = friendTwoName,
                                            onValueChange = { friendTwoName = it.take(20) },
                                            modifier = Modifier.width(410.dp),
                                            placeholder = { Text("Player 2 name") },
                                            colors = TextFieldDefaults.textFieldColors(
                                                backgroundColor = Color(0xFFEAF8FF),
                                                focusedColor = Color.White,
                                                textColor = DeepNavy,
                                                placeholderColor = Color(0xFF526987),
                                            ),
                                        )
                                        Text(
                                            text = "Both players start at the same time with independent randomized patterns, one shield each, and live score pressure.",
                                            color = SoftWhite,
                                            fontSize = 15.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(570.dp),
                                        )
                                        MenuButton("Find local match", FriendPurple, { phase = GamePhase.FriendMatch }, widthDp = 340, heightDp = 66, fontSizeSp = 22)
                                    }
                                }

                                GamePhase.FriendHandoff -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(13.dp),
                                    ) {
                                        Text(
                                            text = "Pass to Player 2",
                                            color = SoftWhite,
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = "$playerName scored $friendOneScore points and reached level $friendOneLevel.",
                                            color = SoftWhite,
                                            fontSize = 19.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = "${cleanPlayerName(friendTwoName).ifEmpty { "Player 2" }} now gets a different random pattern sequence.",
                                            color = SoftWhite,
                                            fontSize = 17.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                        MenuButton("Start Player 2", StartMint, { startRun(friendTwoName.ifEmpty { "Player 2" }, PlayMode.FriendTwo) }, widthDp = 310, heightDp = 68, fontSizeSp = 22)
                                    }
                                }

                                GamePhase.FriendResult -> {
                                    val resultText = if (duelWinnerName.isNotEmpty()) {
                                        "$duelWinnerName wins the live memory duel!"
                                    } else when {
                                        friendOneScore > friendTwoScore -> "${cleanPlayerName(friendOneName).ifEmpty { "Player 1" }} wins the memory duel!"
                                        friendTwoScore > friendOneScore -> "${cleanPlayerName(friendTwoName).ifEmpty { "Player 2" }} wins the memory duel!"
                                        else -> "It is a perfect tie!"
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(13.dp),
                                    ) {
                                        Text(
                                            text = resultText,
                                            color = SoftWhite,
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = "${cleanPlayerName(friendOneName).ifEmpty { "Player 1" }}: $friendOneScore pts • level $friendOneLevel",
                                            color = SoftWhite,
                                            fontSize = 20.sp,
                                        )
                                        Text(
                                            text = "${cleanPlayerName(friendTwoName).ifEmpty { "Player 2" }}: $friendTwoScore pts • level $friendTwoLevel",
                                            color = SoftWhite,
                                            fontSize = 20.sp,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            MenuButton(
                                                "Rematch",
                                                FriendPurple,
                                                {
                                                    phase = GamePhase.FriendRematch
                                                    statusText = "Rematch request ready. Accept to start immediately or decline to stay here."
                                                },
                                                widthDp = 190,
                                                heightDp = 58,
                                                fontSizeSp = 18,
                                            )
                                            MenuButton(
                                                "New match",
                                                StartMint,
                                                { findQuickMatch() },
                                                widthDp = 190,
                                                heightDp = 58,
                                                fontSizeSp = 18,
                                            )
                                            MenuButton(
                                                "Home",
                                                LeaderboardBlue,
                                                { goHome() },
                                                widthDp = 150,
                                                heightDp = 58,
                                                fontSizeSp = 18,
                                            )
                                        }
                                    }
                                }

                                GamePhase.FriendRematch -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = "Rematch request",
                                            color = SoftWhite,
                                            fontSize = 31.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = "${cleanPlayerName(friendOneName).ifEmpty { "Player 1" }} wants another live duel against ${cleanPlayerName(friendTwoName).ifEmpty { "Player 2" }}.",
                                            color = SoftWhite,
                                            fontSize = 17.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(560.dp),
                                        )
                                        Text(
                                            text = "Choose whether the rematch is accepted or declined.",
                                            color = BonusGold,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            MenuButton(
                                                "Accept",
                                                StartMint,
                                                { startFriendMatch() },
                                                widthDp = 190,
                                                heightDp = 58,
                                                fontSizeSp = 18,
                                            )
                                            MenuButton(
                                                "Decline",
                                                WrongRose,
                                                {
                                                    phase = GamePhase.FriendResult
                                                    statusText = "Rematch declined. Choose New match when you are ready."
                                                },
                                                widthDp = 190,
                                                heightDp = 58,
                                                fontSizeSp = 18,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            MenuButton(
                                                "New match",
                                                LeaderboardBlue,
                                                { findQuickMatch() },
                                                widthDp = 190,
                                                heightDp = 52,
                                                fontSizeSp = 17,
                                            )
                                            MenuButton(
                                                "Home",
                                                WrongRose,
                                                { goHome() },
                                                widthDp = 150,
                                                heightDp = 52,
                                                fontSizeSp = 17,
                                            )
                                        }
                                    }
                                }

                                GamePhase.GameOver -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(13.dp),
                                    ) {
                                        Text(
                                            text = "Run complete!",
                                            color = SoftWhite,
                                            fontSize = 34.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = "$playerName scored $score points and reached level $level.",
                                            color = SoftWhite,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            StatChip("BEST SCORE", bestScore.toString(), FriendPurple, widthDp = 132)
                                            StatChip("BEST LEVEL", bestLevel.toString(), StartMint, widthDp = 122)
                                        }
                                        Text(
                                            text = if (level < 30) "Reach level 30 to complete your outer orbit. After that, patterns keep growing infinitely." else "Outer orbit complete! Patterns now grow infinitely without adding tiles.",
                                            color = SoftWhite,
                                            fontSize = 16.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(560.dp),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            MenuButton("Home", LeaderboardBlue, { goHome() }, widthDp = 220, heightDp = 66, fontSizeSp = 21)
                                            MenuButton("Play again", StartMint, { startRun(playerName, playMode) }, widthDp = 270, heightDp = 66, fontSizeSp = 21)
                                        }
                                    }
                                }

                                GamePhase.Showing, GamePhase.Input -> {
                                    val playerOne = cleanPlayerName(friendOneName).ifEmpty { "Player 1" }
                                    val playerTwo = cleanPlayerName(friendTwoName).ifEmpty { "Player 2" }
                                    val playerOneCountry = directoryPlayers.firstOrNull { it.name.equals(playerOne, ignoreCase = true) }?.country ?: CountryOptions[playerCountryIndex]
                                    val playerTwoCountry = directoryPlayers.firstOrNull { it.name.equals(playerTwo, ignoreCase = true) }?.country ?: "Unknown country"
                                    val isFriendDuel = playMode != PlayMode.Solo
                                    val leftPlayer = if (isFriendDuel) {
                                        DuelPlayerUi(
                                            name = playerTwo,
                                            country = playerTwoCountry,
                                            score = opponentSimScore,
                                            level = opponentSimLevel,
                                            shieldText = if (opponentSimShieldAvailable) "READY" else "USED",
                                            status = if (opponentSimFinished) "DONE" else "PLAYING",
                                            active = !opponentSimFinished,
                                        )
                                    } else null
                                    val rightPlayer = if (isFriendDuel) {
                                        DuelPlayerUi(
                                            name = playerOne,
                                            country = playerOneCountry,
                                            score = score,
                                            level = level,
                                            shieldText = if (focusShieldAvailable) "READY" else "USED",
                                            status = "PLAYING",
                                            active = true,
                                        )
                                    } else null
                                    GameplayContent(
                                        playerName = playerName,
                                        score = score,
                                        level = level,
                                        stepText = "${if (phase == GamePhase.Input) inputProgress else activeStep}/${sequence.size}",
                                        focusShieldAvailable = focusShieldAvailable,
                                        inputTimeRemainingMs = inputTimeRemainingMs,
                                        inputTimeLimitMs = inputTimeLimitMsState,
                                        activeTile = activeTile,
                                        activeStep = activeStep,
                                        tapFlashTile = tapFlashTile,
                                        tapFlashKind = tapFlashKind,
                                        expansionMilestone = expansionMilestone,
                                        expansionProgress = expansionProgress,
                                        phase = phase,
                                        duelPlayerLeft = leftPlayer,
                                        duelPlayerRight = rightPlayer,
                                        opponentActiveTile = opponentSimActiveTile,
                                        opponentActiveStep = opponentSimActiveStep,
                                        onTap = { tapCell(it) },
                                    )
                                }
                            }
                        }

                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BottomNav({ goHome() }, { phase = GamePhase.Leaderboard }, { openFriendDirectory() })
                    }
                    }
                }
            }
        },
        initial = { content, attachments ->
            val group = Entity()
            ownedEntities[0] = group
            content.addEntity(group)
            attachments.entity("orbittap-game-panel")?.let { panel ->
                panel.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 1.5f, -1.55f))
                group.addChild(panel)
            }

        },
    )
}
