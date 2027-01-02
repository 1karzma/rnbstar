package com.onek.rnbstar.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.LyricShareRequest
import com.onek.rnbstar.ui.theme.RnBStarColors

@Composable
fun LyricCardShareDialog(
    request: LyricShareRequest,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val initialIndices = remember(request) {
        request.preselectedIndices
            .filter { it in request.allLines.indices }
            .distinct()
            .sorted()
            .take(6)
            .ifEmpty {
                request.allLines.indices.take(4)
            }
    }
    var selectedIndices by remember(request) { mutableStateOf(initialIndices) }

    val selectedLines = remember(selectedIndices, request.allLines) {
        selectedIndices.sorted().mapNotNull { request.allLines.getOrNull(it) }
    }

    val previewBitmap = remember(selectedLines, request.title, request.artist) {
        LyricCardGenerator.renderBitmap(
            lines = selectedLines,
            title = request.title,
            artist = request.artist
        ).asImageBitmap()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(RnBStarColors.OverlayScrim)
            .clickable(onClick = onDismiss)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(RnBStarColors.Surface)
                .border(1.dp, RnBStarColors.Border, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share Lyric Card",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "9:16 ready for WhatsApp Status & Instagram Stories",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                TactileIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close share lyric card",
                    onClick = onDismiss
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RnBStarColors.Bg)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "Lyric card preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(196.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(10.dp))
                )
            }

            Text(
                text = "Selected ${selectedLines.size}/6 lines — tap to toggle",
                color = RnBStarColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 156.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(RnBStarColors.Bg)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(9.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp)
            ) {
                request.allLines.forEachIndexed { idx, line ->
                    val isSelected = selectedIndices.contains(idx)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isSelected) RnBStarColors.TabActiveFill else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) RnBStarColors.Accent else Color.Transparent,
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable {
                                selectedIndices = if (isSelected) {
                                    if (selectedIndices.size <= 1) {
                                        onToast("Keep at least 1 line selected.")
                                        selectedIndices
                                    } else {
                                        selectedIndices - idx
                                    }
                                } else if (selectedIndices.size < 6) {
                                    (selectedIndices + idx).sorted()
                                } else {
                                    onToast("Select up to 6 lines for a lyric card.")
                                    selectedIndices
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = line,
                            color = if (isSelected) RnBStarColors.TextPrimary else RnBStarColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.Border, RoundedCornerShape(9.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Cancel",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Accent)
                        .clickable {
                            LyricCardGenerator.shareLyricCard(
                                context = context,
                                lines = selectedLines,
                                title = request.title,
                                artist = request.artist
                            ).onFailure { err ->
                                onToast(err.message ?: "Failed to share lyric card.")
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Share Card",
                        color = RnBStarColors.AccentInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
