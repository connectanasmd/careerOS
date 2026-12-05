package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.data.AgentMessage
import com.example.data.CareerState
import com.example.data.InputSanitizer
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsCyanDim
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurfaceElevated
import com.example.ui.theme.OsSurfaceGlass
import com.example.ui.theme.OsSurfaceSolid
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary
import kotlinx.coroutines.launch

private val agentQuickCommands = listOf(
    "Finished project",
    "Add Python skill",
    "What next?"
)

private val agentPipelineSteps = listOf(
    "Reading OS state...",
    "Syncing modules...",
    "Writing reply..."
)

@Composable
fun AiCareerAgentPanel(
    careerState: CareerState,
    isLoading: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(careerState.agentMessages.size) {
        if (careerState.agentMessages.isNotEmpty()) {
            listState.animateScrollToItem(careerState.agentMessages.lastIndex)
        }
    }

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = OsSurfaceElevated,
        border = BorderStroke(1.2.dp, OsBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(OsCyanDim),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = OsCyan,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Career Agent",
                            style = MaterialTheme.typography.titleSmall,
                            color = OsTextPrimary
                        )
                        AnimatedCounterText(
                            targetValue = careerState.readinessPercent,
                            suffix = "% ready",
                            color = OsEmerald,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_agent_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Career Agent",
                        tint = OsTextMuted
                    )
                }
            }
            HorizontalDivider(color = OsBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                agentQuickCommands.forEachIndexed { idx, cmd ->
                    val chipInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .saasPressScale(chipInteraction)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = chipInteraction,
                                indication = null,
                                enabled = !isLoading,
                                role = Role.Button,
                                onClickLabel = "Run command: $cmd"
                            ) { onSendMessage(cmd) }
                            .testTag("agent_quick_chip_$idx"),
                        shape = RoundedCornerShape(999.dp),
                        color = OsSurfaceGlass,
                        border = BorderStroke(1.dp, OsBorder)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cmd,
                                style = MaterialTheme.typography.labelSmall,
                                color = OsCyan
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(careerState.agentMessages, key = { it.id }) { msg ->
                    AgentMessageBubble(
                        message = msg,
                        modifier = Modifier.animateItem()
                    )
                }

                if (isLoading) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OsSurfaceGlass,
                            border = BorderStroke(1.2.dp, OsBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SaasBouncingDots(dotColor = OsCyan)
                                Spacer(modifier = Modifier.width(10.dp))
                                SaasPipelineTicker(
                                    steps = agentPipelineSteps,
                                    color = OsTextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                OsErrorBanner(
                    message = errorMessage,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            HorizontalDivider(color = OsBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OsSurfaceSolid)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = InputSanitizer.sanitizeText(it, InputSanitizer.MAX_AGENT_MESSAGE_LENGTH, allowNewlines = true) },
                    placeholder = {
                        Text(
                            text = "Ask or update VeloCareer...",
                            style = MaterialTheme.typography.bodySmall,
                            color = OsTextMuted
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OsCyan,
                        unfocusedBorderColor = OsBorder,
                        focusedTextColor = OsTextPrimary,
                        unfocusedTextColor = OsTextPrimary,
                        focusedContainerColor = OsCanvas,
                        unfocusedContainerColor = OsCanvas
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("agent_chat_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                val sendInteraction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .saasPressScale(sendInteraction)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = sendInteraction,
                            indication = null,
                            enabled = inputText.isNotBlank() && !isLoading
                        ) {
                            val toSend = inputText
                            inputText = ""
                            onSendMessage(toSend)
                        }
                        .testTag("agent_send_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (inputText.isNotBlank() && !isLoading) OsSilver else OsSurfaceGlass
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = if (inputText.isNotBlank() && !isLoading) OsCanvas else OsTextMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentMessageBubble(
    message: AgentMessage,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val initialPx = with(density) { 12.dp.toPx() }
    val alpha = remember(message.id) { Animatable(0f) }
    val offsetY = remember(message.id) { Animatable(initialPx) }

    LaunchedEffect(message.id) {
        launch { alpha.animateTo(1f, tween(220, easing = SaasEaseOutExpo)) }
        launch { offsetY.animateTo(0f, tween(280, easing = SaasEaseOutExpo)) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha.value
                this.translationY = offsetY.value
            },
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (message.isUser) OsCyanDim else OsSurfaceGlass,
            border = BorderStroke(1.2.dp, if (message.isUser) OsCyan.copy(alpha = 0.45f) else OsBorder),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OsTextPrimary
                )
                if (message.appliedActions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        message.appliedActions.forEach { action ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = OsEmeraldDim
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = OsEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = action,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OsEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
