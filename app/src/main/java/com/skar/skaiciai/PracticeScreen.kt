package com.skar.skaiciai

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PracticeScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val choosing = vm.settings.answerMode == AnswerMode.Choose
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Header(vm)

        Spacer(Modifier.weight(1f))

        val q = vm.question
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${q.a} × ${q.b} = ", fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(3.dp, Magenta),
                modifier = Modifier.width(120.dp),
            ) {
                Text(
                    vm.input.ifEmpty { "?" },
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (vm.input.isEmpty()) Color.LightGray else Color.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Fixed height, so the layout doesn't jump when feedback appears.
        Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.TopCenter) {
            when (val f = vm.feedback) {
                is Feedback.Right -> FeedbackText(
                    stringResource(R.string.practice_right, f.question.a, f.question.b, f.question.answer),
                    RightGreen,
                )
                is Feedback.Wrong -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FeedbackText(
                        stringResource(R.string.practice_wrong, f.question.a, f.question.b, f.question.answer),
                        WrongRed,
                    )
                    if (vm.waitingForNext) {
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = vm::next, modifier = Modifier.height(52.dp)) {
                            Text(stringResource(R.string.practice_next), fontSize = 20.sp)
                        }
                    }
                }
                null -> FeedbackText(
                    stringResource(if (choosing) R.string.practice_hint_choose else R.string.practice_hint),
                    Color.Gray,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (choosing) Choices(vm) else Keypad(vm)
    }
}

@Composable
private fun Header(vm: AppViewModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        when (vm.mode) {
            Mode.Round -> Text(
                stringResource(R.string.practice_question_of, vm.questionNumber, vm.settings.roundLength),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Mode.Challenge -> Text(
                stringResource(R.string.practice_time_left, vm.secondsLeft),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (vm.secondsLeft <= 10) WrongRed else Color.Black,
            )
            Mode.Endless -> Text(
                stringResource(R.string.home_endless),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = vm::back) {
            Text(stringResource(R.string.practice_finish), fontSize = 18.sp)
        }
    }
    Row(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.practice_correct_count, vm.correct),
            color = RightGreen,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Spacer(Modifier.width(16.dp))
        Text(
            stringResource(R.string.practice_wrong_count, vm.wrong),
            color = WrongRed,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
    }
}

@Composable
private fun FeedbackText(text: String, color: Color) {
    Text(text, color = color, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
}

@Composable
private fun Choices(vm: AppViewModel) {
    val wrong = vm.feedback as? Feedback.Wrong
    val showing = vm.waitingForNext && wrong != null
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (row in vm.choices.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (value in row) {
                    val colors = when {
                        showing && value == vm.question.answer ->
                            ButtonDefaults.buttonColors(containerColor = RightGreen, contentColor = Color.White)
                        showing && value == wrong?.given ->
                            ButtonDefaults.buttonColors(containerColor = WrongRed, contentColor = Color.White)
                        showing ->
                            ButtonDefaults.buttonColors(containerColor = OffGray, contentColor = Color.Gray)
                        else -> ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Button(
                        onClick = { vm.choose(value) },
                        colors = colors,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(88.dp),
                    ) {
                        Text("$value", fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Keypad(vm: AppViewModel) {
    val enabled = !vm.waitingForNext
    val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (digit in row) {
                    KeyButton("$digit", enabled) { vm.typeDigit(digit) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyButton(stringResource(R.string.key_erase), enabled, fontSize = 18, secondary = true) { vm.erase() }
            KeyButton("0", enabled) { vm.typeDigit(0) }
            KeyButton(stringResource(R.string.key_check), enabled && vm.input.isNotEmpty(), strong = true) { vm.check() }
        }
    }
}

@Composable
private fun RowScope.KeyButton(
    label: String,
    enabled: Boolean,
    fontSize: Int = 30,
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
        modifier = Modifier.weight(1f).height(64.dp),
    ) {
        Text(label, fontSize = fontSize.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
