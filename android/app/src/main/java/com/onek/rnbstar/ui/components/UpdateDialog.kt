package com.onek.rnbstar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular
import com.onek.rnbstar.update.UpdateState
import androidx.compose.ui.text.TextStyle

@Composable
fun UpdateDialog(
    state: UpdateState,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val update = state.availableUpdate ?: return
    val sizeText = if (update.sizeBytes > 0L) {
        " · %.1f MB".format(update.sizeBytes / (1024.0 * 1024.0))
    } else {
        ""
    }

    AlertDialog(
        onDismissRequest = { if (!state.isDownloading) onDismiss() },
        containerColor = RnBStarColors.Surface,
        titleContentColor = RnBStarColors.TextPrimary,
        textContentColor = RnBStarColors.TextSecondary,
        title = {
            Text(
                text = "Update Available",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = RnBStarColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "RnBStar v${update.versionName}$sizeText (current v${state.currentVersionName})",
                    color = RnBStarColors.TextSecondary,
                    fontSize = 13.sp,
                    style = TextStyle().tabular()
                )
                if (update.releaseNotes.isNotBlank()) {
                    Text(
                        text = update.releaseNotes.take(360),
                        color = RnBStarColors.TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
                if (state.isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                color = RnBStarColors.Accent,
                                trackColor = RnBStarColors.Bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = "${(state.progress * 100).toInt().coerceIn(0, 100)}% downloaded",
                                color = RnBStarColors.TextSecondary,
                                fontSize = 12.sp,
                                style = TextStyle().tabular()
                            )
                        } else {
                            LinearProgressIndicator(
                                color = RnBStarColors.Accent,
                                trackColor = RnBStarColors.Bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = "Downloading update...",
                                color = RnBStarColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage,
                        color = RnBStarColors.Red,
                        fontSize = 12.5.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                enabled = !state.isDownloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RnBStarColors.Accent,
                    contentColor = RnBStarColors.AccentInk,
                    disabledContainerColor = RnBStarColors.Surface2,
                    disabledContentColor = RnBStarColors.TextMuted
                ),
                shape = RoundedCornerShape(9.dp)
            ) {
                Text(
                    text = when {
                        state.isDownloading -> "Downloading..."
                        !state.readyToInstallPath.isNullOrBlank() -> "Install Now"
                        else -> "Update Now"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isDownloading
            ) {
                Text(
                    text = "Later",
                    color = RnBStarColors.TextSecondary
                )
            }
        }
    )
}
