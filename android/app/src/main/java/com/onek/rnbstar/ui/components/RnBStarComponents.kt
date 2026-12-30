package com.onek.rnbstar.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.AudioFormat
import com.onek.rnbstar.data.RnBArtist
import com.onek.rnbstar.data.RnBRelease
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.RnBStarImageLoader
import com.onek.rnbstar.data.RnBTrack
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
                contentDescription = "Refresh catalog",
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
    coverUrl: String,
    lyricsLines: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    detail: Boolean = false
) {
    var bitmap by remember(coverUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(coverUrl) {
        bitmap = if (coverUrl.isNotBlank()) RnBStarImageLoader.load(coverUrl) else null
    }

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
        val loaded = bitmap
        when {
            loaded != null -> {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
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
fun ArtistAvatarBox(
    artist: RnBArtist,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(artist.avatarUrl) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(artist.avatarUrl) {
        bitmap = if (artist.avatarUrl.isNotBlank()) RnBStarImageLoader.load(artist.avatarUrl) else null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(RnBStarColors.Surface2, RnBStarColors.Surface)
                )
            )
            .border(1.dp, RnBStarColors.BorderStrong, CircleShape)
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = artist.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = artist.initials.ifBlank { RnBStarDomain.inferInitials(artist.name) }.take(2).uppercase(),
                color = RnBStarColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ReleaseCard(
    release: RnBRelease,
    artist: RnBArtist?,
    isSaved: Boolean,
    onOpenRelease: () -> Unit,
    onFilterArtist: (String) -> Unit,
    onToggleSave: () -> Unit,
    onOpenDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lyricsLines = remember(release) { RnBStarDomain.extractCleanLyricsLines(release) }
    val trackCountLabel = if (release.tracks.size == 1) "1 Track" else "${release.tracks.size} Tracks"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RnBStarColors.Surface)
            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clickable(onClick = onOpenRelease)
        ) {
            AsyncArtworkBox(
                coverUrl = release.coverUrl,
                lyricsLines = lyricsLines,
                contentDescription = "${release.title} cover art",
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(RnBStarColors.Bg.copy(alpha = 0.85f))
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = release.type,
                    color = RnBStarColors.TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isSaved) RnBStarColors.TabActiveFill else RnBStarColors.Bg.copy(alpha = 0.82f))
                    .border(
                        1.dp,
                        if (isSaved) RnBStarColors.Accent else RnBStarColors.Border,
                        CircleShape
                    )
                    .clickable(onClick = onToggleSave)
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove bookmark" else "Save release",
                    tint = if (isSaved) RnBStarColors.Accent else RnBStarColors.TextPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = release.title,
                color = RnBStarColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenRelease)
            )
            if (artist != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = artist.name,
                    color = RnBStarColors.Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onFilterArtist(artist.id) }
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${release.genre} • $trackCountLabel",
                color = RnBStarColors.TextSecondary,
                fontSize = 12.sp,
                style = TextStyle(fontSize = 12.sp).tabular()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(RnBStarColors.Surface2)
                    .border(1.dp, RnBStarColors.BorderStrong, RoundedCornerShape(9.dp))
                    .clickable(onClick = onOpenDownload)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "Free Download",
                    color = RnBStarColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = RnBStarColors.Accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun RnBStarNavDrawer(
    activeView: RnBView,
    savedCount: Int,
    downloadsCount: Int,
    onNavigate: (RnBView) -> Unit,
    onHomeReset: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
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
                icon = Icons.Rounded.Person,
                label = "Artists",
                active = activeView == RnBView.ARTISTS,
                onClick = { onNavigate(RnBView.ARTISTS) }
            )
            DrawerNavItem(
                icon = Icons.Rounded.Album,
                label = "Singles & Albums",
                active = activeView == RnBView.CATALOG,
                onClick = { onNavigate(RnBView.CATALOG) }
            )

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(RnBStarColors.Border)
            )
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "YOUR LIBRARY",
                color = RnBStarColors.TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
            DrawerNavItem(
                icon = Icons.Rounded.BookmarkBorder,
                label = "Saved Releases",
                count = savedCount,
                active = activeView == RnBView.SAVED,
                onClick = { onNavigate(RnBView.SAVED) }
            )
            DrawerNavItem(
                icon = Icons.Rounded.Download,
                label = "Download History",
                count = downloadsCount,
                active = activeView == RnBView.DOWNLOADS,
                onClick = { onNavigate(RnBView.DOWNLOADS) }
            )

            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(RnBStarColors.Border)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "RnBStar v1.0.0 • 100% Free R&B",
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
                    text = "Refresh Catalog",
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
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = RnBStarColors.Accent,
                    modifier = Modifier.size(18.dp)
                )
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
                    text = "${track.artistName} • ${track.formatLabel}",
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
fun DownloadFormatModal(
    release: RnBRelease,
    artist: RnBArtist?,
    track: RnBTrack?,
    onSelectFormat: (AudioFormat) -> Unit,
    onDismiss: () -> Unit
) {
    val lyricsLines = remember(release, track) { RnBStarDomain.extractCleanLyricsLines(release, track) }
    val displayTitle = track?.title?.takeIf { release.type == "Album" } ?: release.title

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
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Free Download",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${release.type} • 100% free — choose your audio format",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                TactileIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close download modal",
                    onClick = onDismiss
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(RnBStarColors.Bg)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                AsyncArtworkBox(
                    coverUrl = release.coverUrl,
                    lyricsLines = lyricsLines,
                    contentDescription = displayTitle,
                    compact = true,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        color = RnBStarColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (artist != null) {
                        Text(
                            text = artist.name,
                            color = RnBStarColors.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AudioFormat.entries.forEach { fmt ->
                    val isExact = RnBStarDomain.hasExactFormat(release, track, fmt)
                    val resolvedUrl = RnBStarDomain.resolveDownloadUrl(release, track, fmt)
                    val enabled = resolvedUrl.isNotBlank()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(RnBStarColors.Surface2)
                            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(10.dp))
                            .clickable(enabled = enabled) { onSelectFormat(fmt) }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(RnBStarColors.TabActiveFill)
                                .border(1.dp, RnBStarColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = fmt.label,
                                color = RnBStarColors.Accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fmt.title,
                                color = if (enabled) RnBStarColors.TextPrimary else RnBStarColors.TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = fmt.desc,
                                color = RnBStarColors.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !enabled -> "Unavailable"
                                isExact -> "Download ↓"
                                else -> "Stream File ↓"
                            },
                            color = if (enabled) RnBStarColors.Accent else RnBStarColors.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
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
