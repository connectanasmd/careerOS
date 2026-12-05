package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerState
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsCard
import com.example.ui.components.OsPillBadge
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.saasPressScale
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsCyanDim
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsIndigo
import com.example.ui.theme.OsIndigoDim
import com.example.ui.theme.OsRose
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary
import com.example.util.ResumePdfExporter
import com.example.viewmodel.CloudSyncStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdentityScreen(
    careerState: CareerState,
    userEmail: String,
    isGuestMode: Boolean,
    cloudSyncStatus: CloudSyncStatus,
    onResumePdfExported: (String) -> Unit,
    onResumePdfError: (String) -> Unit,
    onConnectGoogle: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedTag by remember { mutableStateOf<String?>(null) }
    var exportedFileName by remember { mutableStateOf<String?>(null) }
    val identity = careerState.identity

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("identity_list"),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SaasStaggeredItem(index = 0) {
                OsSectionHeader(
                    module = CareerModule.IDENTITY,
                    badgeText = "Auto Sync"
                )
            }
        }

        item {
            SaasStaggeredItem(index = 1) {
                MorphStepCard(
                    isActive = identity.resumeBullets.isNotEmpty(),
                    modifier = Modifier
                        .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
                        .testTag("identity_live_resume_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = identity.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = OsTextPrimary
                            )
                            Text(
                                text = identity.collegeLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = OsCyan
                            )
                        }
                        OsPillBadge(
                            text = careerState.targetRole,
                            accentColor = OsEmerald,
                            backgroundColor = OsEmeraldDim
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = OsBorder)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "SKILLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = OsTextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (identity.resumeSkills.isEmpty()) {
                        Text(
                            text = "Finish skills in Learn to add them here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OsTextMuted
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            identity.resumeSkills.forEach { sk ->
                                OsPillBadge(text = sk, accentColor = OsCyan, backgroundColor = OsCyanDim)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "RESUME BULLETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = OsTextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (identity.resumeBullets.isEmpty()) {
                        Text(
                            text = "Complete skills or projects to auto-write resume points.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OsTextMuted
                        )
                    } else {
                        identity.resumeBullets.forEach { bullet ->
                            Row(modifier = Modifier.padding(vertical = 3.dp)) {
                                Text(text = "• ", color = OsEmerald, style = MaterialTheme.typography.bodySmall)
                                Text(text = bullet, style = MaterialTheme.typography.bodySmall, color = OsTextPrimary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // One-Tap ATS PDF Resume Export & Share CTA
                    val exportInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            val result = ResumePdfExporter.exportAndShare(context, careerState)
                            result.onSuccess { file ->
                                exportedFileName = file.name
                                onResumePdfExported(file.name)
                            }.onFailure { err ->
                                onResumePdfError(err.localizedMessage ?: "Failed to generate PDF resume.")
                            }
                        },
                        interactionSource = exportInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OsSilver,
                            contentColor = OsCanvas
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .saasPressScale(exportInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("export_resume_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = "Export PDF Resume",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (exportedFileName != null) "PDF Ready • Share Again" else "One-Tap Export PDF Resume",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            SaasStaggeredItem(index = 2) {
                OsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OsPillBadge(text = "LinkedIn", accentColor = OsCyan, backgroundColor = OsCyanDim)
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(identity.linkedInHeadline))
                                copiedTag = "linkedin"
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            AnimatedContent(
                                targetState = copiedTag == "linkedin",
                                transitionSpec = {
                                    (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                                        (scaleOut() + fadeOut())
                                },
                                label = "copyLinkedIn"
                            ) { copied ->
                                Icon(
                                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copy LinkedIn Headline",
                                    tint = if (copied) OsEmerald else OsTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = identity.linkedInHeadline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OsTextPrimary,
                        modifier = Modifier.testTag("identity_linkedin_headline")
                    )
                }
            }
        }

        item {
            SaasStaggeredItem(index = 3) {
                OsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OsPillBadge(text = "GitHub Bio", accentColor = OsIndigo, backgroundColor = OsIndigoDim)
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(identity.gitHubBio))
                                copiedTag = "github"
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            AnimatedContent(
                                targetState = copiedTag == "github",
                                transitionSpec = {
                                    (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                                        (scaleOut() + fadeOut())
                                },
                                label = "copyGithub"
                            ) { copied ->
                                Icon(
                                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copy GitHub Bio",
                                    tint = if (copied) OsEmerald else OsTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = identity.gitHubBio,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = OsTextSecondary,
                        modifier = Modifier.testTag("identity_github_bio")
                    )
                }
            }
        }

        // Cloud Sync Account / Guest Mode Card
        item {
            SaasStaggeredItem(index = 4) {
                OsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isGuestMode) Icons.Filled.Smartphone else Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = when (cloudSyncStatus) {
                                        CloudSyncStatus.SYNCED -> OsEmerald
                                        CloudSyncStatus.SYNCING -> OsCyan
                                        CloudSyncStatus.LOCAL_GUEST -> OsCyan
                                        CloudSyncStatus.ERROR -> OsRose
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (cloudSyncStatus) {
                                        CloudSyncStatus.SYNCED -> "Cloud Synced"
                                        CloudSyncStatus.SYNCING -> "Syncing Workspace..."
                                        CloudSyncStatus.LOCAL_GUEST -> "Guest Mode (On-Device)"
                                        CloudSyncStatus.ERROR -> "Sync Retrying"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OsTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isGuestMode) {
                                    "Saved on this device. Connect Google for cloud backup."
                                } else {
                                    userEmail.ifBlank { "Google Account Connected" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = OsTextSecondary
                            )
                        }

                        if (isGuestMode) {
                            val connectInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = onConnectGoogle,
                                interactionSource = connectInteraction,
                                border = BorderStroke(
                                    1.1.dp,
                                    Brush.linearGradient(
                                        listOf(Color.White, Color(0xFFFB923C))
                                    )
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .saasPressScale(connectInteraction)
                                    .minimumInteractiveComponentSize()
                                    .testTag("connect_google_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Login,
                                    contentDescription = "Sign In",
                                    tint = OsSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sign In",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OsSilver
                                )
                            }
                        } else {
                            val signOutInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = onSignOut,
                                interactionSource = signOutInteraction,
                                border = BorderStroke(
                                    1.1.dp,
                                    Brush.linearGradient(
                                        listOf(Color(0x99FFFFFF), Color(0x55FB7185))
                                    )
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .saasPressScale(signOutInteraction)
                                    .minimumInteractiveComponentSize()
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign Out",
                                    tint = OsRose,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sign Out",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OsRose
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
