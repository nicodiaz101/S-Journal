package com.example.s_journal.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.s_journal.core.designsystem.theme.AnimationTokens
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import kotlinx.coroutines.launch

/**
 * Authentic Samsung One UI Pull-Down Viewing Area (comparing 173908 collapsed vs 174204 expanded):
 * Pulling down on the scrollable body expands the top viewing area smoothly, centering and enlarging
 * the title + subtitle while pushing the rest of the content down toward the comfortable lower thumb zone.
 */
@Composable
fun OneUiCollapsingHeaderContainer(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    initialExpanded: Boolean = true,
    collapsedHeight: Dp = 52.dp,
    expandedHeight: Dp = 152.dp,
    leadingAction: @Composable () -> Unit = {},
    trailingActions: @Composable RowScope.() -> Unit = {},
    content: @Composable (Modifier) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val expandRangePx = with(density) { (expandedHeight - collapsedHeight).toPx().coerceAtLeast(1f) }
    val expansionFraction = remember(initialExpanded) { Animatable(if (initialExpanded) 1f else 0f) }

    val nestedScrollConnection = remember(expandRangePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && expansionFraction.value > 0f) {
                    val deltaFraction = available.y / expandRangePx
                    val newVal = (expansionFraction.value + deltaFraction).coerceIn(0f, 1f)
                    val consumedY = (newVal - expansionFraction.value) * expandRangePx
                    scope.launch { expansionFraction.snapTo(newVal) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 0f && expansionFraction.value < 1f) {
                    val deltaFraction = available.y / expandRangePx
                    val newVal = (expansionFraction.value + deltaFraction).coerceIn(0f, 1f)
                    val consumedY = (newVal - expansionFraction.value) * expandRangePx
                    scope.launch { expansionFraction.snapTo(newVal) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val target = if (expansionFraction.value >= 0.5f) 1f else 0f
                expansionFraction.animateTo(target, AnimationTokens.PanelSpring)
                return super.onPostFling(consumed, available)
            }
        }
    }

    val fraction = expansionFraction.value
    val headerHeight = lerp(collapsedHeight, expandedHeight, fraction)
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography

    Column(
        modifier = modifier.nestedScroll(nestedScrollConnection)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
        ) {
            // Centered Expanded Viewing Area Title + Subtitle
            if (fraction > 0.05f) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp)
                        .alpha(((fraction - 0.15f) / 0.85f).coerceIn(0f, 1f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        style = typography.expandedViewingTitle,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = typography.listItemSummary,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Top Compact Navigation Row (always accessible, title fades in when collapsed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(collapsedHeight)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leadingAction()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .alpha((1f - fraction * 1.4f).coerceIn(0f, 1f))
                ) {
                    Text(
                        text = title,
                        style = typography.collapsedBarTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailingActions
                )
            }
        }

        content(Modifier.weight(1f))
    }
}
