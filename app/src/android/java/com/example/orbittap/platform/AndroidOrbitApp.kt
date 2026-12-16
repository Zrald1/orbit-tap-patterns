package com.example.orbittap.platform

import android.app.Activity
import android.media.SoundPool
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orbittap.R
import com.example.orbittap.realtime.OrbitMatchProgress
import com.example.orbittap.realtime.OrbitPlayer
import com.example.orbittap.realtime.OrbitRealtimeClient
import kotlin.math.ceil
import kotlin.random.Random
import kotlinx.coroutines.delay

private val MobileDeep = Color(0xFF101B3E)
private val MobileNavy = Color(0xFF17264F)
private val MobileSky = Color(0xFF45C7F2)
private val MobileViolet = Color(0xFF8D72E8)
private val MobileWhite = Color(0xFFF8FCFF)
private val MobileMint = Color(0xFF28C99E)
private val MobileGreen = Color(0xFF2ECC71)
private val MobileRose = Color(0xFFFF5A7A)
private val MobileGold = Color(0xFFFFC93C)
private val MobilePurple = Color(0xFF9B5DE5)
private val MobileBlue = Color(0xFF277DA1)
private val MobileShield = Color(0xFF35A7FF)

private val MobileTilePalette = listOf(
    Color(0xFF54BFE8), Color(0xFF55D6B0), Color(0xFF9A88F2),
    Color(0xFFF48AB8), Color(0xFFE85DD8), Color(0xFFF59B72),
    Color(0xFF63CDE3), Color(0xFF7ED585), Color(0xFFB493EA),
    Color(0xFF4CC9F0), Color(0xFF80ED99), Color(0xFFC77DFF),
    Color(0xFFFF8FAB), Color(0xFFFFB703), Color(0xFF90E0EF),
    Color(0xFFF15BB5), Color(0xFF00BBF9), Color(0xFF9B5DE5),
    Color(0xFF00F5D4), Color(0xFFFEE440), Color(0xFFF9844A),
    Color(0xFF4CC9F0), Color(0xFF80ED99), Color(0xFFC77DFF),
    Color(0xFFFF8FAB), Color(0xFFFFB703), Color(0xFF90E0EF),
    Color(0xFFF15BB5), Color(0xFF00BBF9), Color(0xFF9B5DE5),
    Color(0xFF00F5D4), Color(0xFFFEE440), Color(0xFFF9844A),
)

private val MobileCountries = listOf(
    "Philippines", "Japan", "Singapore", "South Korea", "United States",
    "Brazil", "Germany", "France", "Canada", "Australia",
)

private val MobileFallbackNames = listOf(
    "Ava", "Milo", "Nina", "Kai", "Luna", "Enzo", "Maya", "Noah", "Ivy", "Leo",
    "Zara", "Hiro", "Mika", "Sofia", "Luca",
)

private enum class MobileScreen {
    Home,
    Ready,
    Playing,
    Leaderboard,
    Directory,
    Matchmaking,
    MatchLobby,
    GameOver,
    DuelResult,
    RematchDecision,
    ChallengeDecision,
}

private enum class MobileRunPhase {
    Showing,
    Input,
}

private enum class MobileMode {
    Solo,
    Duel,
}

private data class MobilePlayer(
    val name: String,
    val country: String,
    val online: Boolean = false,
    val bestScore: Int = 0,
    val bestLevel: Int = 1,
)

private fun OrbitPlayer.toMobilePlayer(): MobilePlayer {
    return MobilePlayer(name, country, online, bestScore, bestLevel)
}

private fun mobileTileCount(level: Int, duel: Boolean): Int {
    if (duel) return 9
    return when {
        level < 10 -> 9
        level < 13 -> 12
        level < 16 -> 15
        level < 19 -> 18
        level < 22 -> 21
        level < 25 -> 24
        level < 28 -> 27
        level < 30 -> 30
        else -> 33
    }
}

private fun mobilePattern(length: Int, tiles: Int, previousFirst: Int): List<Int> {
    val result = mutableListOf<Int>()
    var last = -1
    repeat(length) { index ->
        var next = Random.nextInt(tiles)
        var guard = 0
        while (guard < 20 && ((index == 0 && next == previousFirst) || (next == last && Random.nextInt(100) < 65))) {
            next = Random.nextInt(tiles)
            guard += 1
        }
        result.add(next)
        last = next
    }
    return result
}

private fun mobileTimeLimit(level: Int): Long {
    return 5000L + (level - 2).coerceAtLeast(0) * 700L
}

private fun mobileBotTarget(): Int = when (Random.nextInt(100)) {
    in 0..9 -> 6
    in 10..34 -> 7
    in 35..64 -> 8
    in 65..85 -> 9
    in 86..95 -> 10
    else -> 11
}

private fun mobileBotDuration(level: Int): Long {
    return 720L + level * 520L + (mobileTimeLimit(level) * 0.58f).toLong() + 650L
}

@Composable
private fun MobileButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = MobileWhite,
            disabledContainerColor = color.copy(alpha = 0.42f),
            disabledContentColor = MobileWhite.copy(alpha = 0.55f),
        ),
        modifier = modifier.height(48.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
    ) {
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun MobileTitle(title: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = MobileWhite,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            color = MobileWhite.copy(alpha = 0.88f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MobileCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MobileNavy.copy(alpha = 0.42f)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun MobileBottomNav(
    onHome: () -> Unit,
    onLeaderboard: () -> Unit,
    onFriends: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        MobileButton("Home", MobileBlue, onHome, Modifier.weight(1f))
        MobileButton("Leaderboard", MobilePurple, onLeaderboard, Modifier.weight(1.2f))
        MobileButton("Friends", MobileMint, onFriends, Modifier.weight(1f))
    }
}

@Composable
private fun CountryCycle(country: String, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MobileButton("<", MobileBlue, onPrevious, Modifier.width(44.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MobileDeep.copy(alpha = 0.42f))
                .border(1.dp, MobileWhite.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(country, color = MobileWhite, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
        MobileButton(">", MobileBlue, onNext, Modifier.width(44.dp))
    }
}

@Composable
private fun MobileTimer(remainingMs: Long, totalMs: Long, active: Boolean) {
    val ratio = if (totalMs > 0) remainingMs.toFloat() / totalMs else 0f
    val color = when {
        !active -> MobileWhite.copy(alpha = 0.55f)
        ratio < 0.25f -> MobileRose
        ratio < 0.5f -> MobileGold
        else -> MobileGreen
    }
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(MobileDeep.copy(alpha = 0.52f))
            .border(5.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TIME", color = MobileWhite.copy(alpha = 0.7f), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                text = if (active) "%.1f".format(remainingMs / 1000f) else "--",
                color = MobileWhite,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun MobileTileGrid(
    tileCount: Int,
    activeTile: Int,
    activeStep: Int,
    tapFlashTile: Int,
    tapFlashCorrect: Boolean,
    interactive: Boolean,
    modifier: Modifier = Modifier,
    cellAspectRatio: Float = 1.22f,
    onTap: (Int) -> Unit,
) {
    val columns = when {
        tileCount <= 9 -> 3
        tileCount <= 16 -> 4
        else -> 5
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        val rows = ceil(tileCount / columns.toFloat()).toInt()
        repeat(rows) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(columns) { column ->
                    val index = row * columns + column
                    if (index < tileCount) {
                        val active = activeTile == index
                        val flashed = tapFlashTile == index
                        val background = when {
                            flashed && tapFlashCorrect -> Color(0xFFFFE66D)
                            flashed -> MobileRose
                            active && activeStep % 3 == 0 -> MobileGold
                            active -> Color(0xFFFF6650)
                            else -> MobileTilePalette[index % MobileTilePalette.size]
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(cellAspectRatio)
                                .clip(RoundedCornerShape(18.dp))
                                .background(background.copy(alpha = if (interactive || active) 1f else 0.52f))
                                .border(
                                    width = if (active || flashed) 4.dp else 0.dp,
                                    color = if (active || flashed) MobileWhite else Color.Transparent,
                                    shape = RoundedCornerShape(18.dp),
                                )
                                .clickable(enabled = interactive) { onTap(index) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = when {
                                    flashed && tapFlashCorrect -> "YES"
                                    flashed -> "TRY"
                                    active && activeStep > 0 -> activeStep.toString()
                                    else -> ""
                                },
                                color = if (active && activeStep % 3 == 0 || flashed && tapFlashCorrect) MobileNavy else MobileWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(label, color = MobileWhite.copy(alpha = 0.72f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(value, color = MobileWhite, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun AndroidOrbitApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("orbit_tap_android", Activity.MODE_PRIVATE) }
    val soundPool = remember { SoundPool.Builder().setMaxStreams(4).build() }
    val correctSound = remember { soundPool.load(context, R.raw.correct, 1) }
    val wrongSound = remember { soundPool.load(context, R.raw.wrong, 1) }
    val levelSound = remember { soundPool.load(context, R.raw.levelup, 1) }
    DisposableEffect(Unit) { onDispose { soundPool.release() } }

    var screen by remember { mutableStateOf(MobileScreen.Home) }
    var mode by remember { mutableStateOf(MobileMode.Solo) }
    var runPhase by remember { mutableStateOf(MobileRunPhase.Showing) }
    var username by remember { mutableStateOf(prefs.getString("player_name", "") ?: "") }
    var countryIndex by remember { mutableStateOf(prefs.getInt("country", 0)) }
    var statusText by remember { mutableStateOf("Choose a mode and train your memory powers.") }
    var feedbackText by remember { mutableStateOf("") }
    var feedbackGood by remember { mutableStateOf(true) }

    var sequence by remember { mutableStateOf(listOf<Int>()) }
    var level by remember { mutableStateOf(1) }
    var score by remember { mutableStateOf(0) }
    var inputProgress by remember { mutableStateOf(0) }
    var activeTile by remember { mutableStateOf(-1) }
    var activeStep by remember { mutableStateOf(0) }
    var tapFlashTile by remember { mutableStateOf(-1) }
    var tapFlashCorrect by remember { mutableStateOf(true) }
    var shieldReady by remember { mutableStateOf(true) }
    var inputRemainingMs by remember { mutableStateOf(0L) }
    var inputLimitMs by remember { mutableStateOf(mobileTimeLimit(1)) }
    var playbackVersion by remember { mutableStateOf(0) }
    var bestScore by remember { mutableStateOf(prefs.getInt("best_score", 0)) }
    var bestLevel by remember { mutableStateOf(prefs.getInt("best_level", 1)) }

    var opponent by remember { mutableStateOf(MobilePlayer("Ava", "Singapore")) }
    var botScore by remember { mutableStateOf(0) }
    var botLevel by remember { mutableStateOf(1) }
    var botStep by remember { mutableStateOf(0) }
    var botShield by remember { mutableStateOf(true) }
    var botFinished by remember { mutableStateOf(false) }
    var botTarget by remember { mutableStateOf(8) }
    var botElapsed by remember { mutableStateOf(0L) }
    var botActiveTile by remember { mutableStateOf(-1) }
    var botVersion by remember { mutableStateOf(0) }
    var duelWinner by remember { mutableStateOf("") }
    var duelReason by remember { mutableStateOf("") }

    var directory by remember { mutableStateOf(listOf(
        MobilePlayer("Mika", "Philippines"), MobilePlayer("Jay", "Philippines"),
        MobilePlayer("Luna", "Japan"), MobilePlayer("Hiro", "Japan"),
        MobilePlayer("Zara", "Singapore"), MobilePlayer("Luca", "Brazil"),
    )) }
    var friendName by remember { mutableStateOf("") }
    var friendCountryIndex by remember { mutableStateOf(0) }
    var friendPage by remember { mutableStateOf(0) }

    val realtime = remember { OrbitRealtimeClient() }
    var realtimeConnected by remember { mutableStateOf(false) }
    var realtimeIdentity by remember { mutableStateOf("") }
    var realtimeMatchId by remember { mutableStateOf("") }
    var realtimeStartAt by remember { mutableStateOf(0L) }
    var realtimeServerNow by remember { mutableStateOf(0L) }
    var matchSearching by remember { mutableStateOf(false) }
    var matchSearchNonce by remember { mutableStateOf(0) }
    var matchmakingDotCount by remember { mutableStateOf(1) }
    var pendingChallengeId by remember { mutableStateOf("") }
    var pendingChallengeFrom by remember { mutableStateOf("") }

    fun playSound(kind: Int) {
        val id = when (kind) {
            1 -> correctSound
            2 -> wrongSound
            else -> levelSound
        }
        if (id != 0) soundPool.play(id, 0.8f, 0.8f, 1, 0, 1f)
    }

    fun feedback(text: String, good: Boolean, sound: Int) {
        feedbackText = text
        feedbackGood = good
        playSound(sound)
    }

    fun startRun(selectedMode: MobileMode) {
        mode = selectedMode
        level = 1
        score = 0
        inputProgress = 0
        shieldReady = true
        activeTile = -1
        activeStep = 0
        tapFlashTile = -1
        inputLimitMs = mobileTimeLimit(1)
        inputRemainingMs = 0
        sequence = mobilePattern(1, mobileTileCount(1, selectedMode == MobileMode.Duel), -1)
        feedbackText = ""
        screen = MobileScreen.Ready
        statusText = if (selectedMode == MobileMode.Duel) {
            "Ready for the live duel? Both players start together."
        } else {
            "Ready? Press Start when you are ready."
        }
    }

    fun resetDuel() {
        botScore = 0
        botLevel = 1
        botStep = 0
        botShield = true
        botFinished = false
        botTarget = mobileBotTarget()
        botElapsed = 0L
        botActiveTile = -1
        botVersion += 1
        duelWinner = ""
        duelReason = ""
    }

    fun startDuel() {
        resetDuel()
        startRun(MobileMode.Duel)
        screen = MobileScreen.Playing
        runPhase = MobileRunPhase.Showing
        playbackVersion += 1
        statusText = "Watch carefully: the pattern is about to shine."
    }

    fun beginPlayingNow() {
        screen = MobileScreen.Playing
        runPhase = MobileRunPhase.Showing
        playbackVersion += 1
        statusText = "Watch carefully: the pattern is about to shine."
    }

    fun resumeLiveDuel(progress: OrbitMatchProgress) {
        mode = MobileMode.Duel
        if (screen != MobileScreen.Playing || sequence.isEmpty()) {
            level = progress.level.coerceAtLeast(1)
            score = progress.score.coerceAtLeast(0)
            shieldReady = progress.shield
            inputProgress = 0
            activeTile = -1
            activeStep = 0
            tapFlashTile = -1
            inputLimitMs = mobileTimeLimit(level)
            inputRemainingMs = 0
            sequence = mobilePattern(level, 9, -1)
            beginPlayingNow()
        }
        statusText = "Reconnected! The live duel resumes from level $level."
    }

    fun completeSoloRun() {
        if (score > bestScore || level > bestLevel) {
            bestScore = maxOf(bestScore, score)
            bestLevel = maxOf(bestLevel, level)
            prefs.edit().putInt("best_score", bestScore).putInt("best_level", bestLevel).apply()
        }
        screen = MobileScreen.GameOver
        statusText = "Great run! You scored $score and reached level $level."
    }

    fun completeDuel(winner: String, reason: String) {
        if (screen == MobileScreen.DuelResult) return
        inputRemainingMs = 0
        activeTile = -1
        botActiveTile = -1
        duelWinner = winner
        duelReason = reason
        screen = MobileScreen.DuelResult
        statusText = reason
    }

    fun finishRun() {
        if (mode == MobileMode.Solo) {
            completeSoloRun()
        } else {
            if (realtimeMatchId.isNotEmpty()) {
                realtime.sendEliminated(realtimeMatchId, level, score)
            }
            completeDuel(opponent.name, "${opponent.name} wins the live memory duel. ${username.ifEmpty { "Player" }} was eliminated at level $level.")
        }
    }

    fun advanceLevel() {
        val completed = level
        score += completed * 10
        level += 1
        inputProgress = 0
        activeTile = -1
        activeStep = 0
        inputLimitMs = mobileTimeLimit(level)
        inputRemainingMs = 0
        sequence = mobilePattern(level, mobileTileCount(level, mode == MobileMode.Duel), sequence.firstOrNull() ?: -1)
        runPhase = MobileRunPhase.Showing
        playbackVersion += 1
        statusText = "Pattern complete! Level $level uses a new random pattern."
        feedback("Level up! Amazing focus.", true, 3)
    }

    fun tapTile(index: Int) {
        if (screen != MobileScreen.Playing || runPhase != MobileRunPhase.Input) return
        tapFlashTile = index
        if (index == sequence.getOrNull(inputProgress)) {
            tapFlashCorrect = true
            inputProgress += 1
            score += 2 + level
            if (inputProgress >= sequence.size) {
                advanceLevel()
            } else {
                feedback("Correct! Nice memory.", true, 1)
            }
        } else {
            tapFlashCorrect = false
            if (shieldReady) {
                shieldReady = false
                inputProgress = 0
                activeTile = -1
                activeStep = 0
                inputRemainingMs = 0
                runPhase = MobileRunPhase.Showing
                playbackVersion += 1
                feedback("Focus Shield saved you! Watch again.", false, 2)
            } else {
                feedback("Great effort!", false, 2)
                finishRun()
            }
        }
    }

    fun timeout() {
        if (runPhase != MobileRunPhase.Input || screen != MobileScreen.Playing) return
        if (shieldReady) {
            shieldReady = false
            inputProgress = 0
            activeTile = -1
            activeStep = 0
            inputRemainingMs = 0
            runPhase = MobileRunPhase.Showing
            playbackVersion += 1
            feedback("Time ran out! Focus Shield saved you.", false, 2)
        } else {
            feedback("Time ran out!", false, 2)
            finishRun()
        }
    }

    fun ensureRealtime(): Boolean {
        val clean = username.trim()
        if (clean.length < 2) {
            statusText = "Enter a username first so other players can find you."
            return false
        }
        val identity = "$clean|${MobileCountries[countryIndex]}"
        if (!realtimeConnected || realtimeIdentity != identity) {
            realtimeIdentity = identity
            realtime.connect(clean, MobileCountries[countryIndex])
            statusText = "Connecting to the live Orbit Tap server..."
        }
        return true
    }

    fun findMatch() {
        if (!ensureRealtime()) return
        realtimeMatchId = ""
        matchSearching = true
        matchSearchNonce += 1
        screen = MobileScreen.Matchmaking
        realtime.findMatch()
        statusText = "Searching for a live opponent"
    }

    fun goHome() {
        val abandoningLiveMatch = realtimeMatchId.isNotEmpty() && (
            screen == MobileScreen.Playing || screen == MobileScreen.Ready || screen == MobileScreen.MatchLobby
        )
        if (abandoningLiveMatch) realtime.leaveMatch(realtimeMatchId)
        realtimeMatchId = ""
        matchSearching = false
        activeTile = -1
        botActiveTile = -1
        inputRemainingMs = 0
        feedbackText = ""
        screen = MobileScreen.Home
        statusText = "Choose a mode and train your memory powers."
    }


    DisposableEffect(realtime) {
        val listener = object : OrbitRealtimeClient.Listener {
            override fun onConnected(player: OrbitPlayer) {
                realtimeConnected = true
                realtimeIdentity = "${player.name}|${player.country}"
                statusText = "Live server connected as ${player.name}."
                realtime.requestRoster()
            }

            override fun onDisconnected(reason: String) {
                realtimeConnected = false
                if (realtimeMatchId.isEmpty()) {
                    statusText = "Live server disconnected. Tap Find match to reconnect."
                }
            }

            override fun onRoster(players: List<OrbitPlayer>, friends: List<OrbitPlayer>) {
                directory = friends
                    .filter { !it.name.equals(username.trim(), ignoreCase = true) }
                    .sortedWith(compareByDescending<OrbitPlayer> { it.online }.thenBy { it.name.lowercase() })
                    .take(15)
                    .map { it.toMobilePlayer() }
            }

            override fun onMatchWaiting() {
                matchSearching = true
                statusText = "Searching for a live opponent..."
            }

            override fun onMatchFound(matchId: String, player: OrbitPlayer, startAt: Long, serverNow: Long, source: String) {
                matchSearching = false
                realtimeMatchId = matchId
                realtimeStartAt = startAt
                realtimeServerNow = serverNow
                opponent = player.toMobilePlayer()
                screen = MobileScreen.MatchLobby
                statusText = "Live match found with ${player.name} from ${player.country}."
                feedback("Live opponent found!", true, 1)
            }

            override fun onMatchResumed(matchId: String, player: OrbitPlayer, youProgress: OrbitMatchProgress, opponentProgress: OrbitMatchProgress, opponentOnline: Boolean) {
                realtimeMatchId = matchId
                matchSearching = false
                opponent = player.toMobilePlayer().copy(online = opponentOnline)
                botLevel = opponentProgress.level
                botScore = opponentProgress.score
                botStep = opponentProgress.step
                botShield = opponentProgress.shield
                botActiveTile = opponentProgress.activeTile
                resumeLiveDuel(youProgress)
                feedback("Live duel restored!", true, 1)
            }

            override fun onOpponentDisconnected(matchId: String, player: OrbitPlayer, reconnectDeadline: Long, graceSeconds: Int) {
                if (matchId != realtimeMatchId) return
                opponent = opponent.copy(online = false)
                statusText = "${player.name} disconnected. They have $graceSeconds seconds to reconnect."
                feedback("Opponent disconnected - waiting.", false, 2)
            }

            override fun onOpponentReconnected(matchId: String, player: OrbitPlayer) {
                if (matchId != realtimeMatchId) return
                opponent = opponent.copy(online = true)
                statusText = "${player.name} reconnected. The duel continues!"
                feedback("Opponent reconnected!", true, 1)
            }

            override fun onOpponentProgress(matchId: String, nextLevel: Int, nextScore: Int, shield: Boolean, step: Int, activeTileIndex: Int) {
                if (matchId != realtimeMatchId) return
                botLevel = nextLevel
                botScore = nextScore
                botStep = step
                botShield = shield
                botActiveTile = activeTileIndex
            }

            override fun onMatchResult(matchId: String, winner: String, winnerKey: String, reason: String) {
                if (realtimeMatchId.isNotEmpty() && matchId != realtimeMatchId) return
                realtimeMatchId = ""
                completeDuel(winner, reason)
            }

            override fun onChallengeReceived(challengeId: String, from: OrbitPlayer) {
                pendingChallengeId = challengeId
                pendingChallengeFrom = from.name
                opponent = from.toMobilePlayer()
                screen = MobileScreen.ChallengeDecision
                statusText = "${from.name} challenged you to a live memory duel."
                feedback("Duel challenge received!", true, 1)
            }

            override fun onChallengeSent(challengeId: String, to: OrbitPlayer) {
                statusText = "Challenge sent to ${to.name}. Waiting for accept..."
            }

            override fun onChallengeDeclined(by: OrbitPlayer) {
                statusText = "${by.name} declined the duel."
                feedback("Challenge declined.", false, 2)
            }

            override fun onFriendAdded(friend: OrbitPlayer) {
                statusText = "${friend.name} was added to your friends."
                feedback("Friend added!", true, 1)
            }

            override fun onError(code: String, message: String) {
                statusText = message
                if (code == "player_offline" || code == "player_not_found" || code == "friend_not_found") {
                    feedback(message, false, 2)
                }
            }
        }
        realtime.setListener(listener)
        onDispose {
            realtime.setListener(null)
            realtime.close()
        }
    }

    LaunchedEffect(username, countryIndex) {
        val clean = username.trim()
        if (clean.length >= 2) {
            delay(800)
            val identity = "$clean|${MobileCountries[countryIndex]}"
            if (!realtimeConnected || realtimeIdentity != identity) {
                realtimeIdentity = identity
                realtime.connect(clean, MobileCountries[countryIndex])
            }
        }
    }

    LaunchedEffect(realtimeMatchId, realtimeStartAt) {
        if (realtimeMatchId.isNotEmpty()) {
            val waitMs = (realtimeStartAt - realtimeServerNow).coerceIn(500L, 5200L)
            statusText = "Live synchronized duel starts in ${ceil(waitMs / 1000.0).toInt()}..."
            delay(waitMs)
            if (realtimeMatchId.isNotEmpty() && screen == MobileScreen.MatchLobby) {
                startDuel()
            }
        }
    }

    LaunchedEffect(matchSearchNonce) {
        if (matchSearchNonce > 0) {
            delay(8500)
            if (matchSearching && realtimeMatchId.isEmpty()) {
                realtime.cancelMatchmaking()
                matchSearching = false
                opponent = MobilePlayer(MobileFallbackNames.random(), MobileCountries.random(), online = false)
                statusText = "No live opponent was available, so a practice match is starting."
                startDuel()
            }
        }
    }

    LaunchedEffect(screen) {
        if (screen == MobileScreen.Matchmaking) {
            while (screen == MobileScreen.Matchmaking) {
                delay(360)
                matchmakingDotCount = (matchmakingDotCount % 3) + 1
            }
        }
    }

    LaunchedEffect(activeTile, activeStep, inputProgress, score, level, shieldReady, screen, runPhase, realtimeMatchId) {
        if (screen == MobileScreen.Playing && mode == MobileMode.Duel && realtimeMatchId.isNotEmpty()) {
            val visibleStep = if (runPhase == MobileRunPhase.Showing) activeStep else inputProgress
            realtime.sendProgress(realtimeMatchId, level, score, shieldReady, visibleStep, activeTile)
        }
    }

    LaunchedEffect(playbackVersion) {
        if (screen == MobileScreen.Playing && runPhase == MobileRunPhase.Showing) {
            delay(650)
            val currentLevel = level
            sequence.forEachIndexed { index, tile ->
                activeStep = index + 1
                activeTile = tile
                delay((640 - currentLevel * 22).coerceAtLeast(285).toLong())
                activeTile = -1
                delay((170 - currentLevel * 3).coerceAtLeast(105).toLong())
            }
            inputProgress = 0
            inputLimitMs = mobileTimeLimit(level)
            inputRemainingMs = inputLimitMs
            runPhase = MobileRunPhase.Input
            statusText = "Your turn! Repeat ${sequence.size} colors before the clock runs out."
        }
    }

    LaunchedEffect(runPhase, screen, level) {
        if (screen == MobileScreen.Playing && runPhase == MobileRunPhase.Input) {
            inputLimitMs = mobileTimeLimit(level)
            inputRemainingMs = inputLimitMs
            while (screen == MobileScreen.Playing && runPhase == MobileRunPhase.Input && inputRemainingMs > 0L) {
                delay(100)
                inputRemainingMs = (inputRemainingMs - 100L).coerceAtLeast(0L)
            }
            if (screen == MobileScreen.Playing && runPhase == MobileRunPhase.Input && inputRemainingMs <= 0L) {
                timeout()
            }
        }
    }

    LaunchedEffect(botVersion, runPhase, screen) {
        if (screen == MobileScreen.Playing && mode == MobileMode.Duel && realtimeMatchId.isEmpty() && !botFinished) {
            var flashClock = 0L
            while (screen == MobileScreen.Playing && mode == MobileMode.Duel && !botFinished) {
                delay(120)
                botElapsed += 120L
                flashClock += 120L
                if (flashClock >= 360L) {
                    flashClock = 0L
                    botActiveTile = Random.nextInt(9)
                    botStep = (botStep % botLevel.coerceAtLeast(1)) + 1
                }
                if (botElapsed >= mobileBotDuration(botLevel)) {
                    if (botLevel >= botTarget) {
                        if (botShield) {
                            botShield = false
                            botElapsed = 0L
                            botStep = 0
                            botActiveTile = -1
                        } else {
                            botFinished = true
                            botActiveTile = -1
                            val winner = username.ifEmpty { "Player" }
                            completeDuel(winner, "$winner wins the live memory duel! ${opponent.name} was eliminated at level $botLevel.")
                        }
                    } else {
                        botScore += botLevel * botLevel * 10 + botLevel * 10
                        botLevel += 1
                        botElapsed = 0L
                        botStep = 0
                        botActiveTile = -1
                    }
                }
            }
        }
    }

    LaunchedEffect(tapFlashTile) {
        if (tapFlashTile >= 0) {
            delay(210)
            tapFlashTile = -1
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MobileSky, MobileViolet))),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            MobileTitle("Orbit Tap Patterns", statusText)
            if (feedbackText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (feedbackGood) MobileGreen else MobileRose)
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(feedbackText, color = MobileWhite, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when (screen) {
                    MobileScreen.Home -> MobileCard {
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it.take(20)
                                prefs.edit().putString("player_name", username).apply()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter username") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MobileWhite,
                                unfocusedTextColor = MobileWhite,
                                focusedContainerColor = MobileDeep.copy(alpha = 0.36f),
                                unfocusedContainerColor = MobileDeep.copy(alpha = 0.30f),
                                focusedBorderColor = MobileMint,
                                unfocusedBorderColor = MobileWhite.copy(alpha = 0.38f),
                                cursorColor = MobileWhite,
                                focusedPlaceholderColor = MobileWhite.copy(alpha = 0.64f),
                                unfocusedPlaceholderColor = MobileWhite.copy(alpha = 0.58f),
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { startRun(MobileMode.Solo) }),
                        )
                        Text("Country", color = MobileWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        CountryCycle(
                            country = MobileCountries[countryIndex],
                            onPrevious = {
                                countryIndex = (countryIndex - 1 + MobileCountries.size) % MobileCountries.size
                                prefs.edit().putInt("country", countryIndex).apply()
                            },
                            onNext = {
                                countryIndex = (countryIndex + 1) % MobileCountries.size
                                prefs.edit().putInt("country", countryIndex).apply()
                            },
                        )
                        MobileButton("Start solo memory run", MobileMint, { startRun(MobileMode.Solo) }, Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            MobileButton("Find match", MobilePurple, { findMatch() }, Modifier.weight(1f))
                            MobileButton("Play with friend", MobileBlue, { screen = MobileScreen.Directory }, Modifier.weight(1.2f))
                        }
                        MobileButton("Exit", MobileRose, { (context as? Activity)?.finish() }, Modifier.width(140.dp))
                        Text(
                            "Memorize the color order, beat the clock, and survive the infinite pattern climb.",
                            color = MobileWhite.copy(alpha = 0.86f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                    }

                    MobileScreen.Ready -> MobileCard {
                        Text("Ready?", color = MobileWhite, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            if (mode == MobileMode.Duel) "You and ${opponent.name} start together. One Focus Shield each." else "You have one Focus Shield. Later patterns continue automatically.",
                            color = MobileWhite,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                        MobileButton("Start", MobileMint, { beginPlayingNow() }, Modifier.fillMaxWidth())
                    }

                    MobileScreen.Playing -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (mode == MobileMode.Duel) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MobileNavy.copy(alpha = 0.38f)),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(CircleShape).background(MobileBlue),
                                        contentAlignment = Alignment.Center,
                                    ) { Text(opponent.name.take(1), color = MobileWhite, fontWeight = FontWeight.ExtraBold) }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${opponent.name} • ${opponent.country}", color = MobileWhite, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("OPPONENT - WATCH", color = MobileWhite.copy(alpha = 0.68f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    MobileStat("SCORE", botScore.toString(), MobilePurple)
                                    MobileStat("LV", botLevel.toString(), MobileMint)
                                    MobileStat("SH", if (botShield) "ON" else "USED", MobileShield)
                                }
                            }
                            MobileTileGrid(
                                tileCount = 9,
                                activeTile = botActiveTile,
                                activeStep = botStep,
                                tapFlashTile = -1,
                                tapFlashCorrect = true,
                                interactive = false,
                                modifier = Modifier.width(188.dp),
                                cellAspectRatio = 1.55f,
                                onTap = {},
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MobileTimer(inputRemainingMs, inputLimitMs, runPhase == MobileRunPhase.Input)
                            Column {
                                Text(
                                    if (mode == MobileMode.Duel) "YOUR BOARD - TAP HERE" else "YOUR BOARD",
                                    color = MobileMint,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    MobileStat("SCORE", score.toString(), MobilePurple)
                                    MobileStat("LV", level.toString(), MobileMint)
                                    MobileStat("STEP", "${if (runPhase == MobileRunPhase.Input) inputProgress else activeStep}/${sequence.size}", MobileRose)
                                    MobileStat("SH", if (shieldReady) "ON" else "USED", MobileShield)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(MobileNavy.copy(alpha = if (mode == MobileMode.Duel) 0.52f else 0.34f))
                                .border(4.dp, if (mode == MobileMode.Duel) MobileMint else MobileWhite.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                                .padding(10.dp),
                        ) {
                            MobileTileGrid(
                                tileCount = mobileTileCount(level, mode == MobileMode.Duel),
                                activeTile = activeTile,
                                activeStep = activeStep,
                                tapFlashTile = tapFlashTile,
                                tapFlashCorrect = tapFlashCorrect,
                                interactive = runPhase == MobileRunPhase.Input,
                                cellAspectRatio = if (mode == MobileMode.Duel) 1.38f else 1.22f,
                                onTap = { tapTile(it) },
                            )
                        }
                        Text(
                            text = if (runPhase == MobileRunPhase.Showing) "Watch the numbered color order." else "Tap the same order before the clock runs out.",
                            color = MobileWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }

                    MobileScreen.Leaderboard -> MobileCard {
                        Text("Leaderboard", color = MobileWhite, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Best score: $bestScore pts", color = MobileWhite, fontSize = 17.sp)
                        Text("Best level: $bestLevel", color = MobileWhite, fontSize = 17.sp)
                        Text("Beat your best run to climb your local leaderboard.", color = MobileWhite.copy(alpha = 0.8f), fontSize = 13.sp, textAlign = TextAlign.Center)
                    }

                    MobileScreen.Directory -> {
                        val pageSize = 4
                        val pageCount = maxOf(1, (directory.size + pageSize - 1) / pageSize)
                        val safePage = friendPage.coerceIn(0, pageCount - 1)
                        val players = directory.drop(safePage * pageSize).take(pageSize)
                        MobileCard {
                            Text("Friend Players", color = MobileWhite, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            OutlinedTextField(
                                value = friendName,
                                onValueChange = { friendName = it.take(20) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Add friend username") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MobileWhite,
                                unfocusedTextColor = MobileWhite,
                                focusedContainerColor = MobileDeep.copy(alpha = 0.36f),
                                unfocusedContainerColor = MobileDeep.copy(alpha = 0.30f),
                                focusedBorderColor = MobileMint,
                                unfocusedBorderColor = MobileWhite.copy(alpha = 0.38f),
                                cursorColor = MobileWhite,
                                focusedPlaceholderColor = MobileWhite.copy(alpha = 0.64f),
                                unfocusedPlaceholderColor = MobileWhite.copy(alpha = 0.58f),
                            ),
                            )
                            CountryCycle(
                                country = MobileCountries[friendCountryIndex],
                                onPrevious = { friendCountryIndex = (friendCountryIndex - 1 + MobileCountries.size) % MobileCountries.size },
                                onNext = { friendCountryIndex = (friendCountryIndex + 1) % MobileCountries.size },
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                MobileButton("Add", MobileMint, {
                                    val clean = friendName.trim()
                                    if (clean.isNotEmpty() && ensureRealtime()) {
                                        realtime.addFriend(clean)
                                        friendName = ""
                                        statusText = "Adding $clean as a friend..."
                                    }
                                }, Modifier.weight(1f))
                                MobileButton("Home", MobileRose, { goHome() }, Modifier.weight(1f))
                            }
                            players.forEachIndexed { index, player ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MobileDeep.copy(alpha = 0.34f))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${safePage * pageSize + index + 1}. ${player.name}", color = MobileWhite, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("${player.country} • ${if (player.online) "ONLINE" else "offline"} • best L${player.bestLevel}", color = MobileGold, fontSize = 11.sp)
                                    }
                                    MobileButton("Duel", MobilePurple, {
                                        if (ensureRealtime()) {
                                            opponent = player
                                            realtime.challenge(player.name)
                                            statusText = "Sending live duel challenge to ${player.name}..."
                                        }
                                    }, Modifier.width(84.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MobileButton("Prev", MobileBlue, { friendPage = (safePage - 1 + pageCount) % pageCount }, Modifier.width(86.dp))
                                Text("Page ${safePage + 1}/$pageCount", color = MobileWhite, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
                                MobileButton("Next", MobileMint, { friendPage = (safePage + 1) % pageCount }, Modifier.width(86.dp))
                            }
                        }
                    }


                    MobileScreen.Matchmaking -> MobileCard {
                        Text("Finding live opponent" + ".".repeat(matchmakingDotCount), color = MobileWhite, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        CircularProgressIndicator(color = MobileMint, trackColor = MobileWhite.copy(alpha = 0.22f), modifier = Modifier.size(72.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(MobileMint))
                            Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(if (matchmakingDotCount >= 2) MobileGold else MobileWhite.copy(alpha = 0.25f)))
                            Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(if (matchmakingDotCount >= 3) MobileRose else MobileWhite.copy(alpha = 0.25f)))
                        }
                        Text("Scanning the live Orbit server for another player.", color = MobileWhite.copy(alpha = 0.84f), fontSize = 13.sp, textAlign = TextAlign.Center)
                        MobileButton("Cancel search", MobileRose, {
                            realtime.cancelMatchmaking()
                            matchSearching = false
                            goHome()
                        }, Modifier.fillMaxWidth())
                    }

                    MobileScreen.ChallengeDecision -> MobileCard {
                        Text("Live duel challenge", color = MobileWhite, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                        Text("$pendingChallengeFrom invited you to a synchronized memory duel.", color = MobileWhite, fontSize = 14.sp, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            MobileButton("Accept", MobileMint, {
                                realtime.challengeResponse(pendingChallengeId, true)
                                pendingChallengeId = ""
                                statusText = "Challenge accepted. Preparing synchronized duel..."
                            }, Modifier.weight(1f))
                            MobileButton("Decline", MobileRose, {
                                realtime.challengeResponse(pendingChallengeId, false)
                                pendingChallengeId = ""
                                screen = MobileScreen.Directory
                            }, Modifier.weight(1f))
                        }
                        MobileButton("Home", MobileRose, { goHome() }, Modifier.fillMaxWidth())
                    }

                    MobileScreen.MatchLobby -> MobileCard {
                        Text("Match found!", color = MobileWhite, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${username.ifEmpty { "Player" }} VS ${opponent.name}", color = MobileGold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Text("Both players start together with one Focus Shield each and independent random patterns.", color = MobileWhite, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Text("Synchronized start is automatic. Get ready!", color = MobileMint, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        MobileButton("Home", MobileRose, { goHome() }, Modifier.fillMaxWidth())
                    }

                    MobileScreen.GameOver -> MobileCard {
                        Text("Run complete!", color = MobileWhite, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                        Text("You scored $score points and reached level $level.", color = MobileWhite, fontSize = 16.sp, textAlign = TextAlign.Center)
                        Text("Best: $bestScore pts • level $bestLevel", color = MobileGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        MobileButton("Play again", MobileMint, { startRun(MobileMode.Solo) }, Modifier.fillMaxWidth())
                        MobileButton("Home", MobileRose, { goHome() }, Modifier.fillMaxWidth())
                    }

                    MobileScreen.DuelResult -> MobileCard {
                        Text(if (duelWinner.isEmpty()) "Duel complete!" else "$duelWinner wins!", color = MobileWhite, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Text(duelReason, color = MobileWhite.copy(alpha = 0.86f), fontSize = 13.sp, textAlign = TextAlign.Center)
                        Text("${username.ifEmpty { "Player" }}: $score pts • level $level", color = MobileWhite, fontSize = 15.sp)
                        Text("${opponent.name}: $botScore pts • level $botLevel", color = MobileWhite, fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            MobileButton("Rematch", MobilePurple, { screen = MobileScreen.RematchDecision }, Modifier.weight(1f))
                            MobileButton("New match", MobileMint, { findMatch() }, Modifier.weight(1.1f))
                        }
                        MobileButton("Home", MobileRose, { goHome() }, Modifier.fillMaxWidth())
                    }

                    MobileScreen.RematchDecision -> MobileCard {
                        Text("Rematch request", color = MobileWhite, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Accept to start immediately or decline to return to the result.", color = MobileWhite, fontSize = 14.sp, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            MobileButton("Accept", MobileMint, { startDuel() }, Modifier.weight(1f))
                            MobileButton("Decline", MobileRose, { screen = MobileScreen.DuelResult }, Modifier.weight(1f))
                        }
                        MobileButton("New match", MobileBlue, { findMatch() }, Modifier.fillMaxWidth())
                        MobileButton("Home", MobileRose, { goHome() }, Modifier.fillMaxWidth())
                    }
                }
            }
            MobileBottomNav(
                onHome = { goHome() },
                onLeaderboard = { screen = MobileScreen.Leaderboard },
                onFriends = { screen = MobileScreen.Directory },
            )
        }
    }
}
