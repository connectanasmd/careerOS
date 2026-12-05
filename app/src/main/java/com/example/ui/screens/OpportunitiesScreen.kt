package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerState
import com.example.data.OpportunityItem
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsCard
import com.example.ui.components.OsPillBadge
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.saasPressScale
import com.example.ui.theme.OsAmber
import com.example.ui.theme.OsAmberDim
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsIndigo
import com.example.ui.theme.OsIndigoDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurface
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary

private val opportunityFilters = listOf("All", "Hackathon", "Open Source", "Competition", "Saved")

@Composable
fun OpportunitiesScreen(
    careerState: CareerState,
    onToggleBookmark: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by rememberSaveable { mutableStateOf("All") }

    val filtered = careerState.opportunities.filter { item ->
        when (activeFilter) {
            "All" -> true
            "Saved" -> item.bookmarked
            else -> item.category.equals(activeFilter, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("opp_list"),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SaasStaggeredItem(index = 0) {
                OsSectionHeader(
                    module = CareerModule.OPPORTUNITIES,
                    badgeText = "${careerState.opportunities.size} Events"
                )
            }
        }

        item {
            SaasStaggeredItem(index = 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    opportunityFilters.forEach { filter ->
                        val selected = filter == activeFilter
                        val chipInteraction = remember { MutableInteractionSource() }
                        val chipBg by animateColorAsState(
                            if (selected) OsSilver else androidx.compose.ui.graphics.Color(0x8C241811),
                            tween(200),
                            label = "fBg"
                        )
                        val filterTag = filter.lowercase().replace(" ", "_")
                        Surface(
                            modifier = Modifier
                                .saasPressScale(chipInteraction)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .semantics { this.selected = selected }
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = null,
                                    role = Role.Tab,
                                    onClickLabel = "Filter by $filter"
                                ) { activeFilter = filter }
                                .testTag("opp_filter_$filterTag"),
                            shape = RoundedCornerShape(999.dp),
                            color = chipBg,
                            border = BorderStroke(
                                1.2.dp,
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    if (selected) {
                                        listOf(
                                            androidx.compose.ui.graphics.Color.White,
                                            androidx.compose.ui.graphics.Color(0xFFFB923C)
                                        )
                                    } else {
                                        listOf(
                                            androidx.compose.ui.graphics.Color(0x88FFFFFF),
                                            androidx.compose.ui.graphics.Color(0x44FB923C)
                                        )
                                    }
                                )
                            )
                        ) {
                            Text(
                                text = filter,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) OsCanvas else OsTextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                OsCard {
                    Text(
                        text = "No events under \"$activeFilter\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OsTextSecondary
                    )
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, item -> item.id }) { idx, item ->
                SaasStaggeredItem(
                    index = idx + 2,
                    modifier = Modifier.animateItem()
                ) {
                    OpportunityCard(
                        item = item,
                        onToggleBookmark = { onToggleBookmark(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OpportunityCard(
    item: OpportunityItem,
    onToggleBookmark: () -> Unit
) {
    MorphStepCard(
        isActive = item.bookmarked
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OsPillBadge(text = item.category, accentColor = OsIndigo, backgroundColor = OsIndigoDim)
                OsPillBadge(text = item.deadline, accentColor = OsAmber, backgroundColor = OsAmberDim)
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("opp_bookmark_${item.id}")
            ) {
                AnimatedContent(
                    targetState = item.bookmarked,
                    transitionSpec = {
                        (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                            (scaleOut() + fadeOut())
                    },
                    label = "bookmarkPop"
                ) { bookmarked ->
                    Icon(
                        imageVector = if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (bookmarked) "Remove bookmark" else "Bookmark",
                        tint = if (bookmarked) OsAmber else OsTextMuted
                    )
                }
            }
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = OsTextPrimary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "${item.organizer} • ${item.locationMode}",
            style = MaterialTheme.typography.bodySmall,
            color = OsTextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.perks,
            style = MaterialTheme.typography.labelLarge,
            color = OsEmerald
        )
        if (item.actionHint.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.actionHint,
                style = MaterialTheme.typography.bodySmall,
                color = OsTextSecondary
            )
        }
    }
}
