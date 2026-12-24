package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import io.github.opensourceit.bhagavadgita.ui.theme.AppColors

@Composable
fun SacredDivider(modifier: Modifier = Modifier) {
    val dividerColor = AppColors.current.divider
    
    // This Row will now stay within the parent padding (24dp), 
    // aligning perfectly with the edges of the shlok cards.
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = dividerColor.copy(alpha = 0.75f)
        )
        Text(
            text = "❈", 
            color = dividerColor.copy(alpha = 0.8f), 
            fontSize = 18.sp,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = dividerColor.copy(alpha = 0.75f)
        )
    }
}
