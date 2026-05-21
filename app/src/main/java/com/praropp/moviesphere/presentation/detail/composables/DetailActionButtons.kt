package com.praropp.moviesphere.presentation.detail.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.praropp.moviesphere.domain.model.DownloadStatus

@Composable
fun DetailActionButtons(
    isInWatchlist: Boolean,
    downloadStatus: DownloadStatus?,
    downloadPercent: Int?,
    downloadBytesDownloaded: Long,
    downloadBytesTotal: Long,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onWatchlistClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // Play button — full width, white
        Button(
            onClick = onPlayClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black,
            ),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Play",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        DownloadControl(
            status = downloadStatus,
            percent = downloadPercent,
            bytesDownloaded = downloadBytesDownloaded,
            bytesTotal = downloadBytesTotal,
            onDownloadClick = onDownloadClick,
            onCancelClick = onCancelDownload,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Icon-only action row: Watchlist · Share
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ActionIconButton(
                icon = {
                    Icon(
                        imageVector = if (isInWatchlist) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = if (isInWatchlist) "Remove from watchlist" else "Add to watchlist",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                },
                label = if (isInWatchlist) "In Watchlist" else "My List",
                onClick = onWatchlistClick,
            )
            ActionIconButton(
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = "Share",
                onClick = {},
            )
        }
    }
}

@Composable
private fun DownloadControl(
    status: DownloadStatus?,
    percent: Int?,
    bytesDownloaded: Long,
    bytesTotal: Long,
    onDownloadClick: () -> Unit,
    onCancelClick: () -> Unit,
) {
    val isActive = status == DownloadStatus.PENDING || status == DownloadStatus.IN_PROGRESS
    val isDone   = status == DownloadStatus.COMPLETED

    if (isActive) {
        ActiveDownloadCard(
            percent = percent,
            bytesDownloaded = bytesDownloaded,
            bytesTotal = bytesTotal,
            isPending = status == DownloadStatus.PENDING,
            onCancelClick = onCancelClick,
        )
    } else {
        val label = when {
            isDone -> "Downloaded"
            status == DownloadStatus.FAILED  -> "Retry download"
            status == DownloadStatus.EXPIRED -> "Re-download"
            else -> "Download"
        }
        Button(
            onClick = onDownloadClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF2B2B2B),
                contentColor = Color.White,
            ),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Icon(
                imageVector = if (isDone) Icons.Filled.Check else Icons.Filled.Download,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    percent: Int?,
    bytesDownloaded: Long,
    bytesTotal: Long,
    isPending: Boolean,
    onCancelClick: () -> Unit,
) {
    val percentLabel = percent?.let { "$it%" } ?: "—"
    val sizeLabel = if (bytesTotal > 0L)
        "${formatBytes(bytesDownloaded)} / ${formatBytes(bytesTotal)}"
    else if (bytesDownloaded > 0L) formatBytes(bytesDownloaded)
    else null
    val remainingLabel = if (bytesTotal > 0L && bytesDownloaded > 0L)
        "${formatBytes((bytesTotal - bytesDownloaded).coerceAtLeast(0L))} left"
    else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2B2B2B))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPending) "Starting download…" else "Downloading $percentLabel",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onCancelClick,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancel download",
                    tint = Color.White,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (percent != null) {
            LinearProgressIndicator(
                progress = { percent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = Color.White,
                trackColor = Color(0xFF4A4A4A),
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = Color.White,
                trackColor = Color(0xFF4A4A4A),
            )
        }

        if (sizeLabel != null || remainingLabel != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = sizeLabel.orEmpty(),
                    color = Color(0xFFB3B3B3),
                    fontSize = 12.sp,
                )
                if (remainingLabel != null) {
                    Text(
                        text = remainingLabel,
                        color = Color(0xFFB3B3B3),
                        fontSize = 12.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Secondary tappable cancel target across the whole bottom strip so a
        // sloppy tap still hits "Cancel". Mirrors the notification action.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1A1A1A))
                .clickable(onClick = onCancelClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Cancel",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ActionIconButton(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
            icon()
        }
        Text(
            text = label,
            color = Color(0xFFB3B3B3),
            fontSize = 11.sp,
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb < 1024) "%.1f MB".format(mb) else "%.2f GB".format(mb / 1024.0)
}
