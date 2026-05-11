package com.praropp.moviesphere.presentation.search.composables

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SearchHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Search",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
        )

        // AI/Sparkle icon
        IconButton(onClick = {}) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Smart search",
                tint = Color(0xFFFF8A70),
                modifier = Modifier.size(24.dp),
            )
        }

        // Download icon
        IconButton(onClick = {}) {
            Icon(
                imageVector = Icons.Outlined.FileDownload,
                contentDescription = "Downloads",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }

        // Notification bell with badge
        IconButton(onClick = {}) {
            BadgedBox(
                badge = {
                    Badge(containerColor = Color(0xFFE50914)) {
                        Text(text = "1", color = Color.White, fontSize = 10.sp)
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
