package com.personal.paylog.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii

@Composable
fun HeroCard(
    label: String,
    value: String,
    caption: String,
    change: String?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Radii.Hero)
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                .background(
                    color = Palette.LimeDeep.copy(alpha = 0.6f),
                    shape = shape,
                ),
        )
        Column(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .background(
                    brush = Palette.HeroGradient,
                    shape = shape,
                )
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Pill(
                text = label,
                containerColor = Palette.OnPastel.copy(alpha = 0.08f),
                contentColor = Palette.OnPastel,
            )
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (fadeIn(tween(250)) + slideInVertically(tween(250)) { height -> height / 4 })
                        .togetherWith(
                            fadeOut(tween(250)) + slideOutVertically(tween(250)) { height -> -height / 4 },
                        )
                },
                contentAlignment = Alignment.Center,
                label = "hero_value",
            ) { targetValue ->
                BasicText(
                    text = targetValue,
                    style = MaterialTheme.typography.displayLarge,
                    maxLines = 1,
                    color = { Palette.OnPastel },
                    autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 60.sp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.OnPastelSecondary,
                )
                if (change != null) {
                    Text(
                        text = change,
                        style = MaterialTheme.typography.labelMedium,
                        color = Palette.OnPastel,
                    )
                }
            }
        }
    }
}
