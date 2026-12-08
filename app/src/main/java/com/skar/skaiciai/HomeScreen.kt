package com.skar.skaiciai

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("×", fontSize = 96.sp, fontWeight = FontWeight.Bold, color = Magenta)
        Text(
            stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.home_subtitle), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        Row {
            Text(stringResource(R.string.home_stars, vm.progress.stars), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(24.dp))
            Text(
                stringResource(R.string.home_streak, vm.progress.currentStreak(today())),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(28.dp))

        BigButton(
            stringResource(R.string.home_start),
            stringResource(R.string.home_start_count, vm.settings.roundLength),
            onClick = vm::startRound,
        )
        Spacer(Modifier.height(12.dp))
        BigButton(
            stringResource(R.string.home_challenge),
            stringResource(R.string.home_challenge_time, CHALLENGE_SECONDS),
            filled = false,
            onClick = vm::startChallenge,
        )
        Spacer(Modifier.height(12.dp))
        BigButton(
            stringResource(R.string.home_endless),
            stringResource(R.string.home_endless_sub),
            filled = false,
            onClick = vm::startEndless,
        )
        Spacer(Modifier.height(12.dp))
        BigButton(
            stringResource(R.string.home_fall),
            stringResource(R.string.home_fall_sub),
            filled = false,
            onClick = { vm.go(Screen.FallStart) },
        )
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { vm.go(Screen.Table) }, modifier = Modifier.weight(1f).height(52.dp)) {
                Text(stringResource(R.string.home_table), fontSize = 18.sp)
            }
            OutlinedButton(onClick = { vm.go(Screen.Progress) }, modifier = Modifier.weight(1f).height(52.dp)) {
                Text(stringResource(R.string.home_progress), fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { vm.go(Screen.Options) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.home_options), fontSize = 18.sp)
        }
    }
}
