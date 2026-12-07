package com.skar.skaiciai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Gold = Color(0xFFFFB300)
val OffGray = Color(0xFFEEEEEE)

fun masteryColor(m: Mastery): Color = when (m) {
    Mastery.New -> Color(0xFFE0E0E0)
    Mastery.Weak -> Color(0xFFEF9A9A)
    Mastery.Learning -> Color(0xFFFFE082)
    Mastery.Known -> Color(0xFFA5D6A7)
}

@Composable
fun masteryName(m: Mastery): String = stringResource(
    when (m) {
        Mastery.New -> R.string.mastery_new
        Mastery.Weak -> R.string.mastery_weak
        Mastery.Learning -> R.string.mastery_learning
        Mastery.Known -> R.string.mastery_known
    },
)

@Composable
fun badgeName(b: Badge): String = stringResource(
    when (b) {
        Badge.FirstRound -> R.string.badge_first_round
        Badge.PerfectRound -> R.string.badge_perfect_round
        Badge.Streak3 -> R.string.badge_streak3
        Badge.Streak7 -> R.string.badge_streak7
        Badge.Right100 -> R.string.badge_right100
        Badge.Fast20 -> R.string.badge_fast20
        Badge.Master -> R.string.badge_master
    },
)

@Composable
fun badgeDescription(b: Badge): String = stringResource(
    when (b) {
        Badge.FirstRound -> R.string.badge_first_round_desc
        Badge.PerfectRound -> R.string.badge_perfect_round_desc
        Badge.Streak3 -> R.string.badge_streak3_desc
        Badge.Streak7 -> R.string.badge_streak7_desc
        Badge.Right100 -> R.string.badge_right100_desc
        Badge.Fast20 -> R.string.badge_fast20_desc
        Badge.Master -> R.string.badge_master_desc
    },
)

/** "← Atgal" link and a screen title. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    TextButton(onClick = onBack) {
        Text("← " + stringResource(R.string.back), fontSize = 18.sp)
    }
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

/** A button that looks filled when [selected] and grey when not. */
@Composable
fun RowScope.ChoiceButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    fontSize: Int = 18,
    onClick: () -> Unit,
) {
    val colors = if (selected) {
        ButtonDefaults.buttonColors()
    } else {
        ButtonDefaults.buttonColors(containerColor = OffGray, contentColor = Color.DarkGray)
    }
    Button(
        onClick = onClick,
        colors = colors,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(4.dp),
        modifier = modifier.weight(1f),
    ) {
        Text(label, fontSize = fontSize.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** The numbers 1–10 as two rows of square buttons. */
@Composable
fun NumberGrid(isSelected: (Int) -> Boolean, onClick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in TABLE_NUMBERS.chunked(5)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (n in row) {
                    ChoiceButton("$n", isSelected(n), Modifier.aspectRatio(1f), fontSize = 26) { onClick(n) }
                }
            }
        }
    }
}

/** Three stars, filled in gold up to [count]. */
@Composable
fun Stars(count: Int, size: Int = 56) {
    Row {
        repeat(3) { i ->
            Text("★", fontSize = size.sp, color = if (i < count) Gold else Color(0xFFDDDDDD))
        }
    }
}

fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun BigButton(text: String, sub: String? = null, filled: Boolean = true, onClick: () -> Unit) {
    val colors = if (filled) {
        ButtonDefaults.buttonColors()
    } else {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
    Button(
        onClick = onClick,
        colors = colors,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(if (sub != null) 76.dp else 60.dp),
    ) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            Text(text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            if (sub != null) Text(sub, fontSize = 15.sp)
        }
    }
}
