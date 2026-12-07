package com.skar.skaiciai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OptionsScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    var keepOneWarning by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val s = vm.settings

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader(stringResource(R.string.options_title), vm::back)
        Spacer(Modifier.height(24.dp))

        SectionTitle(stringResource(R.string.options_numbers))
        Text(stringResource(R.string.options_numbers_help), color = Color.Gray)
        Spacer(Modifier.height(16.dp))
        NumberGrid(isSelected = { it in s.numbers }, onClick = { keepOneWarning = !vm.toggleNumber(it) })
        Box(Modifier.height(28.dp).padding(top = 4.dp)) {
            if (keepOneWarning) Text(stringResource(R.string.options_keep_one), color = WrongRed)
        }
        OutlinedButton(onClick = { vm.selectAll(); keepOneWarning = false }) {
            Text(stringResource(R.string.options_all))
        }

        Spacer(Modifier.height(24.dp))
        SwitchRow(stringResource(R.string.options_any_second), s.anySecond, vm::setAnySecond)
        Text(stringResource(R.string.options_any_second_help), color = Color.Gray)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.options_count, s.questions().size), fontWeight = FontWeight.Bold)

        Spacer(Modifier.height(32.dp))
        SectionTitle(stringResource(R.string.options_round_length))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            for (n in ROUND_LENGTHS) {
                ChoiceButton("$n", s.roundLength == n, Modifier.height(52.dp)) { vm.setRoundLength(n) }
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle(stringResource(R.string.options_answer_mode))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ChoiceButton(stringResource(R.string.options_mode_type), s.answerMode == AnswerMode.Type, Modifier.height(52.dp)) {
                vm.setAnswerMode(AnswerMode.Type)
            }
            ChoiceButton(stringResource(R.string.options_mode_choose), s.answerMode == AnswerMode.Choose, Modifier.height(52.dp)) {
                vm.setAnswerMode(AnswerMode.Choose)
            }
        }

        Spacer(Modifier.height(24.dp))
        SwitchRow(stringResource(R.string.options_sound), s.sound, vm::setSound)

        Spacer(Modifier.height(32.dp))
        TextButton(onClick = { confirmReset = true }) {
            Text(stringResource(R.string.options_reset), color = WrongRed)
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.options_reset_title)) },
            text = { Text(stringResource(R.string.options_reset_text)) },
            confirmButton = {
                TextButton(onClick = { vm.resetProgress(); confirmReset = false }) {
                    Text(stringResource(R.string.options_reset_confirm), color = WrongRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.options_reset_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp))
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
