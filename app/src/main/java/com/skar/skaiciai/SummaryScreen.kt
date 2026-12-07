package com.skar.skaiciai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SummaryScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val s = vm.summary ?: return
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (s.mode == Mode.Round) R.string.summary_round_title else R.string.summary_challenge_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Stars(s.stars)
        Spacer(Modifier.height(8.dp))

        if (s.mode == Mode.Round) {
            Text(stringResource(R.string.summary_score, s.right, s.total), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.summary_time, formatTime(s.timeMs)), fontSize = 18.sp, color = Color.Gray)
        } else {
            Text(
                stringResource(R.string.summary_challenge_score, CHALLENGE_SECONDS, s.right),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            if (s.newRecord) {
                Text(stringResource(R.string.summary_new_record), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Magenta)
            } else {
                Text(stringResource(R.string.summary_record, s.challengeBest), fontSize = 18.sp, color = Color.Gray)
            }
        }

        if (s.newBadges.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.summary_new_badge), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Magenta)
            for (b in s.newBadges) {
                Text("🏅 " + badgeName(b), fontSize = 20.sp)
            }
        }

        Spacer(Modifier.height(20.dp))
        if (s.missed.isNotEmpty()) {
            Text(stringResource(R.string.summary_missed), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            for (q in s.missed) {
                Text("${q.a} × ${q.b} = ${q.answer}", fontSize = 24.sp, color = WrongRed)
            }
        } else if (s.mode == Mode.Round) {
            Text(stringResource(R.string.summary_perfect), fontSize = 20.sp, color = RightGreen, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(28.dp))
        BigButton(stringResource(R.string.summary_again), onClick = vm::again)
        Spacer(Modifier.height(12.dp))
        BigButton(stringResource(R.string.summary_home), filled = false, onClick = vm::back)
    }
}
