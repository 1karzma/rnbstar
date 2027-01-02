package com.onek.rnbstar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.RnBView
import com.onek.rnbstar.media.RnBPlaybackState
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular

@Composable
fun RnBStarTopBar(
    isRefreshing: Boolean,
    onHomeClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(RnBStarColors.Bg)
            .statusBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onHomeClick)
            ) {
                Text(
                    text = "RNBSTAR",
                    color = RnBStarColors.TextMuted,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Music",
                    color = RnBStarColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            TactileIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Refresh music",
                active = isRefreshing,
                onClick = onRefreshClick
            )
            Spacer(modifier = Modifier.width(8.dp))
            TactileIconButton(
                icon = Icons.Rounded.Menu,
                contentDescription = "Open navigation menu",
                onClick = onMenuClick
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(RnBStarColors.Border)
        )
    }
}

@Composable
fun TactileIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    active: Boolean = false,
    tint: Color = RnBStarColors.TextPrimary
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) RnBStarColors.TabActiveFill else RnBStarColors.Surface2)
            .border(
                width = 1.dp,
                color = if (active) RnBStarColors.Accent else RnBStarColors.Border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) RnBStarColors.TabActiveFill else RnBStarColors.Surface)
            .border(
                width = 1.dp,
                color = if (selected) RnBStarColors.Accent else RnBStarColors.Border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) RnBStarColors.TextPrimary else RnBStarColors.TextSecondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = if (selected) RnBStarColors.TextPrimary else RnBStarColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            style = TextStyle(fontSize = 12.sp).tabular()
        )
    }
}

@Composable
fun InlineSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLeadingIcon: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(RnBStarColors.Surface)
            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (showLeadingIcon) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = RnBStarColors.TextMuted,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = RnBStarColors.TextMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = RnBStarColors.TextPrimary,
                    fontSize = 13.sp
                ),
                cursorBrush = SolidColor(RnBStarColors.Accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(RnBStarColors.Surface2)
                    .clickable { onQueryChange("") }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = RnBStarColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun RnBStarBrandMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sx = w / 36f
        val sy = h / 36f

        val starPath = Path().apply {
            moveTo(18f * sx, 3.2f * sy)
            lineTo(22.1f * sx, 11.7f * sy)
            lineTo(31.4f * sx, 13f * sy)
            lineTo(24.7f * sx, 19.6f * sy)
            lineTo(26.3f * sx, 28.9f * sy)
            lineTo(18f * sx, 24.5f * sy)
            lineTo(9.7f * sx, 28.9f * sy)
            lineTo(11.3f * sx, 19.6f * sy)
            lineTo(4.6f * sx, 13f * sy)
            lineTo(13.9f * sx, 11.7f * sy)
            close()
        }
        drawPath(starPath, color = RnBStarColors.Accent.copy(alpha = 0.14f))
        drawPath(
            starPath,
            color = RnBStarColors.Accent,
            style = Stroke(width = 2f * sx, join = StrokeJoin.Round)
        )

        val wavePath = Path().apply {
            moveTo(8.5f * sx, 18f * sy)
            lineTo(12.2f * sx, 18f * sy)
            lineTo(14.3f * sx, 13.5f * sy)
            lineTo(17.3f * sx, 22.8f * sy)
            lineTo(20.2f * sx, 14.8f * sy)
            lineTo(22.3f * sx, 18f * sy)
            lineTo(27.5f * sx, 18f * sy)
        }
        drawPath(
            wavePath,
            color = RnBStarColors.Accent,
            style = Stroke(width = 2.1f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun AsyncArtworkBox(
    lyricsLines: List<String>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    detail: Boolean = false
) {
    // Lyrics-only display: cover art is intentionally disabled on RnBStar
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(
                        RnBStarColors.Surface,
                        Color(0xFF1B2232),
                        RnBStarColors.Bg
                    )
                )
            )
    ) {
        when {
            lyricsLines.isNotEmpty() && compact -> {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                ) {
                    Text(
                        text = "LYR",
                        color = RnBStarColors.Accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = lyricsLines.first(),
                        color = RnBStarColors.TextSecondary,
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            lyricsLines.isNotEmpty() && detail -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "LYRICS",
                        color = RnBStarColors.Accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    lyricsLines.take(8).forEach { line ->
                        Text(
                            text = line,
                            color = RnBStarColors.TextPrimary.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            lyricsLines.isNotEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    lyricsLines.take(4).forEach { line ->
                        Text(
                            text = line,
                            color = RnBStarColors.TextPrimary.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            else -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (minOf(size.width, size.height) * 0.28f).coerceAtLeast(8f)
                    drawCircle(
                        color = RnBStarColors.Accent.copy(alpha = 0.30f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (compact) 1.5.dp.toPx() else 2.dp.toPx())
                    )
                    drawCircle(
                        color = RnBStarColors.Accent.copy(alpha = 0.22f),
                        radius = (radius * 0.28f).coerceAtLeast(3f),
                        center = center
                    )
                }
            }
        }
    }
}

@Composable
fun RnBStarNavDrawer(
    activeView: RnBView,
    playlistsCount: Int,
    downloadsCount: Int,
    userHandle: String?,
    dailyNotificationsEnabled: Boolean,
    onToggleDailyNotifications: (Boolean) -> Unit,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onNavigate: (RnBView) -> Unit,
    onHomeReset: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            val pInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pInfo.versionName?.takeIf { it.isNotBlank() } ?: "1.0.8"
        }.getOrDefault("1.0.8")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RnBStarColors.OverlayScrim)
            .clickable(onClick = onDismiss)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(292.dp)
                .align(Alignment.CenterEnd)
                .background(RnBStarColors.Surface)
                .border(1.dp, RnBStarColors.Border)
                .clickable(enabled = false) {}
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onHomeReset)
                ) {
                    RnBStarBrandMark(modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "RnBStar",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TactileIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close navigation menu",
                    onClick = onDismiss
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "BROWSE",
                color = RnBStarColors.TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
            DrawerNavItem(
                icon = Icons.Rounded.Explore,
                label = "Music",
                active = activeView == RnBView.DISCOVER,
                onClick = { onNavigate(RnBView.DISCOVER) }
            )
            DrawerNavItem(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                label = "Playlists",
                count = playlistsCount,
                active = activeView == RnBView.PLAYLISTS,
                onClick = { onNavigate(RnBView.PLAYLISTS) }
            )
            DrawerNavItem(
                icon = Icons.Rounded.Download,
                label = "Downloads",
                count = downloadsCount,
                active = activeView == RnBView.DOWNLOADS,
                onClick = { onNavigate(RnBView.DOWNLOADS) }
            )
            DrawerNavItem(
                icon = Icons.Rounded.MailOutline,
                label = "Contact",
                active = activeView == RnBView.CONTACT,
                onClick = { onNavigate(RnBView.CONTACT) }
            )

            Spacer(modifier = Modifier.weight(1f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(RnBStarColors.Surface2)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(9.dp))
                    .clickable { onToggleDailyNotifications(!dailyNotificationsEnabled) }
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = if (dailyNotificationsEnabled) RnBStarColors.Accent else RnBStarColors.TextMuted,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily 3 PM drop alerts",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Mon–Fri • 15:00 EAT max",
                        color = RnBStarColors.TextMuted,
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = dailyNotificationsEnabled,
                    onCheckedChange = onToggleDailyNotifications,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RnBStarColors.AccentInk,
                        checkedTrackColor = RnBStarColors.Accent,
                        uncheckedThumbColor = RnBStarColors.TextSecondary,
                        uncheckedTrackColor = RnBStarColors.Bg,
                        uncheckedBorderColor = RnBStarColors.Border
                    )
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(RnBStarColors.Border)
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (!userHandle.isNullOrBlank()) {
                val initials = userHandle.removePrefix("@").take(2).uppercase().ifBlank { "1K" }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.Border, RoundedCornerShape(9.dp))
                        .padding(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(RnBStarColors.Accent.copy(alpha = 0.18f))
                    ) {
                        Text(
                            text = initials,
                            color = RnBStarColors.Accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userHandle,
                            color = RnBStarColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Signed in",
                            color = RnBStarColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(RnBStarColors.Surface)
                            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(7.dp))
                            .clickable(onClick = onSignOut)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Sign out",
                            color = RnBStarColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.Accent.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenAuth)
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = "Log In / Sign Up",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "RnBStar v$appVersion • 100% Free Lossless FLAC",
                color = RnBStarColors.TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(RnBStarColors.Accent)
                    .clickable {
                        onRefresh()
                        onDismiss()
                    }
                    .padding(vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = RnBStarColors.AccentInk,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Refresh Music",
                    color = RnBStarColors.AccentInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    count: Int = 0,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) RnBStarColors.TabActiveFill else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (active) RnBStarColors.Accent.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) RnBStarColors.Accent else RnBStarColors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = if (active) RnBStarColors.TextPrimary else RnBStarColors.TextSecondary,
            fontSize = 14.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                color = RnBStarColors.TextSecondary,
                fontSize = 12.sp,
                style = TextStyle(fontSize = 12.sp).tabular()
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    playback: RnBPlaybackState,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playback.currentTrack ?: return
    val progress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(RnBStarColors.Bg)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(RnBStarColors.Surface)
            .border(1.dp, RnBStarColors.BorderStrong, RoundedCornerShape(12.dp))
            .clickable(onClick = onExpand)
    ) {
        LinearProgressIndicator(
            progress = { progress },
            color = RnBStarColors.Accent,
            trackColor = RnBStarColors.Border,
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RnBStarColors.Surface2)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(8.dp))
            ) {
                if (playback.isBuffering) {
                    CircularProgressIndicator(
                        color = RnBStarColors.Accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = RnBStarColors.Accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = RnBStarColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (playback.isBuffering) "${track.artistName} • Buffering..." else track.artistName,
                    color = RnBStarColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            TactileIconButton(
                icon = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                onClick = onTogglePlay
            )
            Spacer(modifier = Modifier.width(6.dp))
            TactileIconButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Next track",
                onClick = onNext
            )
        }
    }
}

@Composable
fun QueueDialog(
    playback: RnBPlaybackState,
    onPlayIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(RnBStarColors.OverlayScrim)
            .clickable(onClick = onDismiss)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(RnBStarColors.Surface)
                .border(1.dp, RnBStarColors.Border, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {}
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Up Next (${playback.queue.size})",
                    color = RnBStarColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold).tabular()
                )
                TactileIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close queue",
                    onClick = onDismiss
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (playback.queue.isEmpty()) {
                Text(
                    text = "No tracks in queue.",
                    color = RnBStarColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    items(playback.queue.size) { idx ->
                        val item = playback.queue[idx]
                        val active = item.key == playback.currentTrack?.key
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) RnBStarColors.TabActiveFill else RnBStarColors.Surface2)
                                .border(
                                    1.dp,
                                    if (active) RnBStarColors.Accent else RnBStarColors.Border,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    onPlayIndex(idx)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = RnBStarColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    color = RnBStarColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = RnBStarDomain.formatDurationSeconds(item.durationSec),
                                color = RnBStarColors.TextMuted,
                                fontSize = 11.sp,
                                style = TextStyle(fontSize = 11.sp).tabular()
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.Border, RoundedCornerShape(7.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Close",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun RnBStarToast(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(RnBStarColors.Surface2)
            .border(1.dp, RnBStarColors.BorderStrong, RoundedCornerShape(999.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = message,
            color = RnBStarColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SignInDialog(
    onConfirmHandle: (String) -> Boolean,
    onInvalidSpace: () -> Unit,
    onDismiss: () -> Unit
) {
    var stepHandle by remember { mutableStateOf(false) }
    var handleInput by remember { mutableStateOf("") }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(RnBStarColors.OverlayScrim)
            .clickable(onClick = onDismiss)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(RnBStarColors.Surface)
                .border(1.dp, RnBStarColors.Border, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sign in to RnBStar",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Attach your @handle automatically when sending messages.",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                TactileIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close sign in dialog",
                    onClick = onDismiss
                )
            }

            if (!stepHandle) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.BorderStrong, RoundedCornerShape(9.dp))
                        .clickable { stepHandle = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Continue with Google",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "All streams and downloads on RnBStar remain 100% free — no payment info ever required.",
                    color = RnBStarColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Confirm your @handle",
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
                        if (handleInput.isEmpty()) {
                            Text(
                                text = "@YourHandle",
                                color = RnBStarColors.TextMuted,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = handleInput,
                            onValueChange = { raw ->
                                if (raw.any { it.isWhitespace() }) {
                                    onInvalidSpace()
                                }
                                handleInput = raw.replace(Regex("\\s+"), "").take(21)
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = RnBStarColors.TextPrimary,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(RnBStarColors.Accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        text = "Handles start with @ and cannot contain spaces.",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(RnBStarColors.Surface2)
                            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(9.dp))
                            .clickable { stepHandle = false }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Back",
                            color = RnBStarColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(RnBStarColors.Accent)
                            .clickable { onConfirmHandle(handleInput) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Save & Continue",
                            color = RnBStarColors.AccentInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
