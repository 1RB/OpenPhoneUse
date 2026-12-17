package com.phoneuse.ui.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.i18n.tr
import com.phoneuse.ui.theme.pu

/** A new chat before its first message: one line, and the composer below it. */
@Composable
fun HomeContent(modifier: Modifier = Modifier) {
    Box(modifier.padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
        Text(
            tr("What should I do for you?", "무엇을 해 드릴까요?"),
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            color = pu.text,
            textAlign = TextAlign.Center,
        )
    }
}
