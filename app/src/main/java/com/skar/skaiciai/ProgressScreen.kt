package com.skar.skaiciai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProgressScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val p = vm.progress
    var picked by remember { mutableStateOf<Question?>(null) }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader(stringResource(R.string.progress_title), vm::back)
        Spacer(Modifier.height(16.dp))

        ProgressGrid(p, picked) { picked = it }
        Spacer(Modifier.height(8.dp))
        val q = picked
        if (q != null) {
            val s = p.stats(Fact.of(q))
            Text(
                stringResource(R.string.progress_cell, q.a, q.b, q.answer, s.right, s.wrong),
                fontWeight = FontWeight.Bold,
            )
        } else {
            Text(stringResource(R.string.progress_grid_help), color = Color.Gray)
        }
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth()) {
            Legend(Mastery.New, Modifier.weight(1f))
            Legend(Mastery.Weak, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth()) {
            Legend(Mastery.Learning, Modifier.weight(1f))
            Legend(Mastery.Known, Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        val known = Fact.ALL.count { p.stats(it).mastery == Mastery.Known }
        StatLine(stringResource(R.string.progress_known_count, known, Fact.ALL.size))
        StatLine(stringResource(R.string.progress_stars, p.stars))
        StatLine(stringResource(R.string.progress_streak, p.currentStreak(today()), p.bestStreak))
        StatLine(stringResource(R.string.progress_rounds, p.roundsCompleted))
        StatLine(stringResource(R.string.progress_right, p.totalRight))
        StatLine(stringResource(R.string.progress_challenge, p.challengeBest))

        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.progress_badges), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        val earned = p.badges()
        for (b in Badge.values()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 6.dp).alpha(if (b in earned) 1f else 0.35f),
            ) {
                Text("🏅", fontSize = 30.sp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(badgeName(b), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(badgeDescription(b), color = Color.Gray)
                }
            }
        }
    }
}

/** The whole 10×10 table, each cell coloured by how well it's known. */
@Composable
private fun ProgressGrid(p: Progress, picked: Question?, onPick: (Question) -> Unit) {
    Column {
        Row {
            HeaderCell("×")
            for (b in TABLE_NUMBERS) HeaderCell("$b")
        }
        for (a in TABLE_NUMBERS) {
            Row {
                HeaderCell("$a")
                for (b in TABLE_NUMBERS) {
                    val q = Question(a, b)
                    val selected = picked != null && Fact.of(picked) == Fact.of(q)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(1.dp)
                            .background(masteryColor(p.mastery(q)), RoundedCornerShape(4.dp))
                            .then(
                                if (selected) Modifier.border(2.dp, Magenta, RoundedCornerShape(4.dp)) else Modifier,
                            )
                            .clickable { onPick(q) },
                    ) {
                        Text("${q.answer}", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderCell(text: String) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).aspectRatio(1f)) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Magenta)
    }
}

@Composable
private fun Legend(m: Mastery, modifier: Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(vertical = 3.dp)) {
        Box(Modifier.size(18.dp).background(masteryColor(m), RoundedCornerShape(4.dp)))
        Spacer(Modifier.width(8.dp))
        Text(masteryName(m))
    }
}

@Composable
private fun StatLine(text: String) {
    Text(text, fontSize = 18.sp, modifier = Modifier.padding(vertical = 2.dp))
}
