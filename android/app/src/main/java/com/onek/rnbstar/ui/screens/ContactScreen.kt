package com.onek.rnbstar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.viewmodel.RnBStarUiState

@Composable
fun ContactScreen(
    state: RnBStarUiState,
    onOpenAuth: () -> Unit,
    onSubmit: (String, () -> Unit) -> Unit,
    onClearSent: () -> Unit,
    modifier: Modifier = Modifier
) {
    var message by rememberSaveable { mutableStateOf("") }
    val userHandle = state.userHandle

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RnBStarColors.Bg)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Contact",
                color = RnBStarColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Request a song, submit your music, report an issue, or send us a note.",
                color = RnBStarColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        if (userHandle.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RnBStarColors.Surface)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sign in to send a message",
                    color = RnBStarColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Sign in to your RnBStar account so your @handle is attached automatically.",
                    color = RnBStarColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Accent)
                        .clickable(onClick = onOpenAuth)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Sign In",
                        color = RnBStarColors.AccentInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            if (state.contactSent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Green.copy(alpha = 0.14f))
                        .border(1.dp, RnBStarColors.Green.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = "Message sent. Thanks for reaching out!",
                        color = RnBStarColors.Green,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RnBStarColors.Surface)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Your @handle",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(RnBStarColors.Bg)
                            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(9.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = userHandle,
                            color = RnBStarColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Message",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        contentAlignment = Alignment.TopStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(RnBStarColors.Bg)
                            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(9.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        if (message.isEmpty()) {
                            Text(
                                text = "Request a track, submit music, report an issue, or say hello...",
                                color = RnBStarColors.TextMuted,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                        BasicTextField(
                            value = message,
                            onValueChange = {
                                message = it.take(1500)
                                if (state.contactSent) onClearSent()
                            },
                            enabled = !state.contactSending,
                            singleLine = false,
                            textStyle = TextStyle(
                                color = RnBStarColors.TextPrimary,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            ),
                            cursorBrush = SolidColor(RnBStarColors.Accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 98.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .alpha(if (state.contactSending) 0.65f else 1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Accent)
                        .clickable(enabled = !state.contactSending) {
                            onSubmit(message) {
                                message = ""
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (state.contactSending) {
                        CircularProgressIndicator(
                            color = RnBStarColors.AccentInk,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sending...",
                            color = RnBStarColors.AccentInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "Send Message",
                            color = RnBStarColors.AccentInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
