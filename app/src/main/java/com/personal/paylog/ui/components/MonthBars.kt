package com.personal.paylog.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.personal.paylog.ui.theme.Palette
import com.personal.paylog.ui.theme.Radii

data class MonthBar(val label: String, val valueLabel: String, val fraction: Float, val description: String)

@Composable
fun MonthBars(bars: List<MonthBar>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex, bars.size) {
        if (selectedIndex in bars.indices) {
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
            if (item == null || item.offset < info.viewportStartOffset ||
                item.offset + item.size > info.viewportEndOffset
            ) {
                listState.animateScrollToItem(selectedIndex)
            }
        }
    }
    LazyRow(
        modifier = modifier,
        state = listState,
        reverseLayout = true,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(bars) { index, bar ->
            val selected = index == selectedIndex
            val height by animateDpAsState(
                targetValue = (96.dp * bar.fraction.coerceIn(0f, 1f)).coerceAtLeast(4.dp),
                animationSpec = tween(300),
                label = "monthBarHeight",
            )
            Column(
                modifier = Modifier.widthIn(min = 56.dp)
                    .clearAndSetSemantics {
                        contentDescription = bar.description
                        this.selected = selected
                        role = Role.Tab
                        onClick {
                            onSelect(index)
                            true
                        }
                    }
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val textColor = if (selected) Palette.TextPrimary else Palette.TextSecondary
                Text(
                    bar.valueLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                )
                Box(Modifier.height(96.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.width(40.dp).height(height).background(
                            if (selected) Palette.Lime else Palette.SurfaceRaised,
                            RoundedCornerShape(Radii.Chip),
                        ),
                    )
                }
                Text(
                    bar.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
