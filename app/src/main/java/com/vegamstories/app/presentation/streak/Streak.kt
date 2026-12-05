package com.vegamstories.app.presentation.streak

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vegamstories.app.R
import com.vegamstories.app.domain.model.PAGES_FOR_A_DAY
import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.presentation.LocalSplashDone
import com.vegamstories.app.presentation.reader.Confetti
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import com.vegamstories.app.domain.model.Leaderboard
import com.vegamstories.app.domain.model.LeaderboardEntry
import com.vegamstories.app.presentation.profile.Avatar
import com.vegamstories.app.presentation.profile.AvatarImage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The 🔥 chip for a top bar (Home, Bookshelf); tapping it opens the streak card. */
@Composable
fun StreakButton(viewModel: StreakViewModel = hiltViewModel()) {
    val streak by viewModel.streak.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    StreakChip(streak = streak, onClick = { open = true })
    if (open) {
        StreakSheet(
            streak = streak,
            leaderboard = leaderboard,
            onShowLeaderboard = viewModel::loadLeaderboard,
            onDismiss = { open = false },
        )
    }
}

/**
 * "🔥 7". Faded while today isn't read yet, so it nudges without nagging; full once it is, with
 * a little flicker.
 */
@Composable
fun StreakChip(streak: ReadingStreak, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = pluralStringResource(R.plurals.cd_streak, streak.current, streak.current)
    val flicker = rememberInfiniteTransition(label = "flame")
    val scale by flicker.animateFloat(
        initialValue = 1f,
        targetValue = if (streak.readToday) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flame scale",
    )
    Row(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(if (streak.readToday) FlameGlow else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag(STREAK_CHIP_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "🔥",
            fontSize = 16.sp,
            modifier = Modifier
                .alpha(if (streak.readToday) 1f else 0.4f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                },
        )
        Spacer(Modifier.width(3.dp))
        Text(
            streak.current.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (streak.readToday) FlameInk else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The streak card: the count, this week, today's pages, the best streak and the next goal. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakSheet(
    streak: ReadingStreak,
    leaderboard: Leaderboard,
    onShowLeaderboard: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        var showBoard by rememberSaveable { mutableStateOf(false) }
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            SheetTabs(
                showBoard = showBoard,
                onSelect = { board ->
                    if (board && !showBoard) onShowLeaderboard()
                    showBoard = board
                },
            )
            Spacer(Modifier.height(16.dp))
            if (showBoard) {
                LeaderboardList(leaderboard, onRetry = onShowLeaderboard)
            } else {
                StreakCard(streak)
            }
        }
    }
}

/** "My streak" | "Leaderboard". */
@Composable
private fun SheetTabs(showBoard: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .padding(4.dp),
    ) {
        listOf(false to R.string.streak_tab_mine, true to R.string.streak_tab_leaderboard).forEach { (board, label) ->
            val selected = board == showBoard
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable(role = Role.Tab, onClick = { onSelect(board) })
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The top streaks; this reader's row is highlighted, and shown at the end when it's further down. */
@Composable
fun LeaderboardList(leaderboard: Leaderboard, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 260.dp).testTag(LEADERBOARD_TAG),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (leaderboard) {
            Leaderboard.Loading -> CircularProgressIndicator(color = FlameInk, modifier = Modifier.padding(top = 80.dp))
            Leaderboard.NoProfile -> BoardMessage("👤", stringResource(R.string.leaderboard_no_profile))
            Leaderboard.NoInternet -> BoardMessage("📡", stringResource(R.string.leaderboard_no_internet)) {
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            is Leaderboard.Loaded -> {
                val entries = leaderboard.entries
                if (entries.isEmpty()) {
                    BoardMessage("🔥", stringResource(R.string.leaderboard_empty))
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = 460.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(entries, key = { "${it.rank}-${it.username}" }) { LeaderboardRow(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardMessage(emoji: String, text: String, action: @Composable () -> Unit = {}) {
    Column(Modifier.padding(horizontal = 32.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 40.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

@Composable
private fun LeaderboardRow(entry: LeaderboardEntry) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (entry.isMe) FlameGlow else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) {
            val medal = when (entry.rank) {
                1 -> "🥇"
                2 -> "🥈"
                3 -> "🥉"
                else -> null
            }
            if (medal != null) {
                Text(medal, fontSize = 22.sp)
            } else {
                Text(
                    entry.rank.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        AvatarImage(Avatar.of(entry.avatarId), size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (entry.isMe) stringResource(R.string.leaderboard_you, entry.username) else entry.username,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (entry.isMe) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.leaderboard_best, entry.best),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text("🔥 ${entry.streak}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = FlameInk)
    }
}

@Composable
fun StreakCard(streak: ReadingStreak, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp).testTag(STREAK_CARD_TAG),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🔥", fontSize = 56.sp, modifier = Modifier.alpha(if (streak.current > 0) 1f else 0.4f))
        Text(
            stringResource(R.string.streak_days, streak.current),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(
                when {
                    streak.readToday -> R.string.streak_read_today
                    streak.current > 0 -> R.string.streak_keep_going
                    else -> R.string.streak_start
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(20.dp))
        WeekDots(streak.week)

        if (!streak.readToday) {
            Spacer(Modifier.height(20.dp))
            val pages = streak.pagesToday.coerceAtMost(PAGES_FOR_A_DAY)
            Text(
                stringResource(R.string.streak_pages_today, pages, PAGES_FOR_A_DAY),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { pages / PAGES_FOR_A_DAY.toFloat() },
                color = FlameInk,
                trackColor = FlameGlow,
                modifier = Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(50)),
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBox(stringResource(R.string.streak_best), pluralStringResource(R.plurals.streak_days_short, streak.best, streak.best), Modifier.weight(1f))
            val next = streak.nextMilestone
            StatBox(
                stringResource(R.string.streak_next),
                if (next == null) "🏆" else stringResource(R.string.streak_next_value, next, next - streak.current),
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.streak_how, PAGES_FOR_A_DAY),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The last 7 days with their weekday letters; a flame on each reading day, today ringed. */
@Composable
private fun WeekDots(week: List<Boolean>) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val letters = remember(locale) {
        val format = SimpleDateFormat("EEEEE", locale)
        (6 downTo 0).map { back ->
            format.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -back) }.time)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        week.forEachIndexed { i, read ->
            val isToday = i == week.lastIndex
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (read) FlameGlow else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        .then(if (isToday) Modifier.border(2.dp, FlameInk, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (read) Text("🔥", fontSize = 15.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    letters[i],
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

/**
 * Over Home: a milestone reached and not celebrated yet. Waits for the splash (and the intro) to
 * go; shown once per milestone of a streak.
 */
@Composable
fun StreakMilestoneHost(viewModel: StreakViewModel = hiltViewModel()) {
    val milestone by viewModel.milestone.collectAsStateWithLifecycle()
    val splashDone = LocalSplashDone.current
    val shown = milestone
    if (shown != null && splashDone) {
        StreakMilestone(days = shown, onDone = { viewModel.onMilestoneCelebrated(shown) })
    }
}

/** The mascot cheering on a cream card, the streak's count, and confetti. */
@Composable
fun StreakMilestone(days: Int, onDone: () -> Unit) {
    val appear = remember { Animatable(0f) }
    val jump = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
        repeat(2) {
            jump.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            jump.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f * appear.value.coerceIn(0f, 1f)))
            // Taps outside the card do nothing: the button closes it.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .testTag(STREAK_MILESTONE_TAG),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Confetti(origin = Offset(constraints.maxWidth / 2f, constraints.maxHeight * 0.4f), seed = days)
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MilestoneCream,
            contentColor = MilestoneInk,
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    val s = 0.6f + 0.4f * appear.value
                    scaleX = s
                    scaleY = s
                    alpha = appear.value.coerceIn(0f, 1f)
                },
        ) {
            Column(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.mascot_cheer),
                    contentDescription = null,
                    modifier = Modifier
                        .height(170.dp)
                        .graphicsLayer { translationY = -jump.value * 18.dp.toPx() },
                )
                Spacer(Modifier.height(8.dp))
                Text("🔥 $days", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = FlameInk)
                Text(
                    stringResource(R.string.streak_milestone_title, days),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.streak_milestone_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MilestoneInk.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(containerColor = MilestoneTeal, contentColor = Color.White),
                ) {
                    Text(stringResource(R.string.streak_milestone_ok), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

const val STREAK_CHIP_TAG = "streak chip"
const val STREAK_CARD_TAG = "streak card"
const val STREAK_MILESTONE_TAG = "streak milestone"
const val LEADERBOARD_TAG = "leaderboard"

private val FlameInk = Color(0xFFF4511E)
private val FlameGlow = Color(0x33FF9800)

/** The intro video's cream and ink, so the mascot sits on its own background. */
private val MilestoneCream = Color(0xFFFFF8EC)
private val MilestoneInk = Color(0xFF2B2118)
private val MilestoneTeal = Color(0xFF2E7D80)
