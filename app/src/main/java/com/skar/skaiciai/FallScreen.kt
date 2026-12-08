package com.skar.skaiciai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

private val FrozenGray = Color(0xFF9E9E9E)

/** Pick Easy or Normal and the starting speed, see the best score, and start. */
@Composable
fun FallStartScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val d = vm.settings.difficulty
    val speed = vm.settings.fallSpeed
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader(stringResource(R.string.fall_title), onBack = vm::back)
        Column(Modifier.padding(8.dp)) {
            Text(stringResource(R.string.fall_rules), fontSize = 18.sp)
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.fall_difficulty), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceButton(stringResource(R.string.fall_easy), d == Difficulty.Easy, Modifier.height(52.dp)) {
                    vm.setDifficulty(Difficulty.Easy)
                }
                ChoiceButton(stringResource(R.string.fall_normal), d == Difficulty.Normal, Modifier.height(52.dp)) {
                    vm.setDifficulty(Difficulty.Normal)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(if (d == Difficulty.Easy) R.string.fall_easy_help else R.string.fall_normal_help),
                color = Color.Gray,
                fontSize = 16.sp,
            )
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.fall_speed), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((value, label) in listOf(
                    FallSpeed.VerySlow to R.string.fall_speed_very_slow,
                    FallSpeed.Slow to R.string.fall_speed_slow,
                    FallSpeed.Normal to R.string.fall_speed_normal,
                )) {
                    ChoiceButton(stringResource(label), speed == value, Modifier.height(52.dp), fontSize = 16) {
                        vm.setFallSpeed(value)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.fall_best, vm.progress.fallBest(d, speed)),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(24.dp))
            BigButton(stringResource(R.string.fall_play), onClick = vm::startFall)
        }
    }
}

@Composable
fun FallScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    // Stop the equation from falling while the app is in the background.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> vm.pauseFall()
                Lifecycle.Event.ON_START -> vm.resumeFall()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val result = vm.fallResult
    if (result != null) {
        FallResultView(vm, result, modifier)
        return
    }

    Column(modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.fall_level, vm.fallLevel), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(16.dp))
            Text(
                stringResource(R.string.fall_score, vm.fallScore),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = RightGreen,
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = vm::back) {
                Text(stringResource(R.string.practice_finish), fontSize = 18.sp)
            }
        }

        Well(vm, Modifier.weight(1f).fillMaxWidth())

        Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
            val (text, color) = when (val m = vm.fallMessage) {
                is FallMessage.Right ->
                    stringResource(R.string.practice_right, m.question.a, m.question.b, m.question.answer) to RightGreen
                is FallMessage.Frozen ->
                    stringResource(R.string.fall_frozen, m.question.a, m.question.b, m.question.answer) to WrongRed
                FallMessage.TryAgain -> stringResource(R.string.fall_try_again) to WrongRed
                null -> "" to Color.Gray
            }
            Text(text, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }

        if (vm.settings.answerMode == AnswerMode.Choose) FallChoices(vm) else FallKeypad(vm)
    }
}

/** The well: empty rows, the falling equation, and frozen rows at the bottom. */
@Composable
private fun Well(vm: AppViewModel, modifier: Modifier) {
    val rows = FallGame.ROWS
    val frozen = vm.fallFrozen
    val floor = rows - frozen.size
    Column(
        modifier
            .border(BorderStroke(3.dp, Magenta), RoundedCornerShape(8.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (i in 0 until rows) {
            val rowModifier = Modifier.weight(1f).fillMaxWidth()
            when {
                i >= floor -> {
                    // Row i from the top; frozen[0] is the bottom row.
                    val q = frozen[rows - 1 - i]
                    Box(
                        rowModifier.background(FrozenGray, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${q.a} × ${q.b} = ${q.answer}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                i == vm.fallRow -> Box(rowModifier, contentAlignment = Alignment.Center) {
                    FallingEquation(vm)
                }
                else -> Spacer(rowModifier)
            }
        }
    }
}

@Composable
private fun FallingEquation(vm: AppViewModel) {
    val q = vm.fallQuestion
    val typing = vm.settings.answerMode == AnswerMode.Type
    val answer = if (typing && vm.fallInput.isNotEmpty()) vm.fallInput else "?"
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(2.dp, Magenta),
    ) {
        Text(
            "${q.a} × ${q.b} = $answer",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun FallChoices(vm: AppViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in vm.fallChoices.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (value in row) {
                    val used = value in vm.fallWrongChoices
                    Button(
                        onClick = { vm.fallChoose(value) },
                        enabled = !used,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            disabledContainerColor = OffGray,
                            disabledContentColor = WrongRed,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(72.dp),
                    ) {
                        Text("$value", fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FallKeypad(vm: AppViewModel) {
    val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (digit in row) FallKey("$digit") { vm.fallType(digit) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FallKey(stringResource(R.string.key_erase), fontSize = 18, secondary = true) { vm.fallErase() }
            FallKey("0") { vm.fallType(0) }
            FallKey(stringResource(R.string.key_check), enabled = vm.fallInput.isNotEmpty(), strong = true) {
                vm.fallCheck()
            }
        }
    }
}

@Composable
private fun RowScope.FallKey(
    label: String,
    enabled: Boolean = true,
    fontSize: Int = 28,
    secondary: Boolean = false,
    strong: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = when {
        strong -> ButtonDefaults.buttonColors()
        secondary -> ButtonDefaults.buttonColors(containerColor = OffGray, contentColor = Color.Black)
        else -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).height(56.dp),
    ) {
        Text(label, fontSize = fontSize.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun FallResultView(vm: AppViewModel, r: FallResult, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.fall_over_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Stars(r.stars)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.fall_over_score, r.score, r.level), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (r.newRecord) {
            Text(stringResource(R.string.summary_new_record), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Magenta)
        } else {
            Text(stringResource(R.string.summary_record, r.best), fontSize = 18.sp, color = Color.Gray)
        }

        if (r.newBadges.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.summary_new_badge), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Magenta)
            for (b in r.newBadges) Text("🏅 " + badgeName(b), fontSize = 20.sp)
        }

        if (r.missed.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.summary_missed), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            for (q in r.missed) {
                Text("${q.a} × ${q.b} = ${q.answer}", fontSize = 24.sp, color = WrongRed, textAlign = TextAlign.Center)
            }
        }

        Spacer(Modifier.height(28.dp))
        BigButton(stringResource(R.string.summary_again), onClick = vm::startFall)
        Spacer(Modifier.height(12.dp))
        BigButton(stringResource(R.string.summary_home), filled = false, onClick = { vm.go(Screen.Home) })
    }
}
