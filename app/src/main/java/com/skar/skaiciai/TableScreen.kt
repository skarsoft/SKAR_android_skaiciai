package com.skar.skaiciai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp

@Composable
fun TableScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    var number by remember { mutableStateOf(vm.settings.numbers.minOrNull() ?: 2) }
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader(stringResource(R.string.table_title), vm::back)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.table_help), color = Color.Gray, modifier = Modifier.padding(horizontal = 8.dp))
        Spacer(Modifier.height(16.dp))
        NumberGrid(isSelected = { it == number }, onClick = { number = it })
        Spacer(Modifier.height(16.dp))

        for (b in TABLE_NUMBERS) {
            val q = Question(number, b)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (b % 2 == 0) Color(0xFFFAF0FA) else Color.White, RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text("$number × $b = ", fontSize = 28.sp)
                Text("${q.answer}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Magenta)
                Spacer(Modifier.weight(1f))
                // How well this fact is known, same colours as on the progress screen.
                Box(Modifier.size(16.dp).background(masteryColor(vm.progress.mastery(q)), CircleShape))
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
