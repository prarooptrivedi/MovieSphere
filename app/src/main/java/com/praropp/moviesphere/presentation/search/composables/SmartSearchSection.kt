package com.praropp.moviesphere.presentation.search.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val rowOne = listOf(
    "surviving against the odds",
    "myths and legends",
    "true crime stories",
)
private val rowTwo = listOf(
    "based on kids books",
    "something I can watch with family",
    "feel good movies",
)

@Composable
fun SmartSearchSection(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        // Title row: label + BETA badge
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Try a new way to search",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .border(1.dp, Color(0xFFE50914), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "BETA",
                    color = Color(0xFFE50914),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Row 1 chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rowOne.forEach { suggestion -> SuggestionChip(text = suggestion) }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 2 chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rowTwo.forEach { suggestion -> SuggestionChip(text = suggestion) }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Learn More button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A1A1A), RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(24.dp))
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Learn More",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SuggestionChip(text: String) {
    Row(
        modifier = Modifier
            .background(Color(0xFF1E1E1E), RoundedCornerShape(24.dp))
            .border(1.dp, Color(0xFF2E2E2E), RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = Color(0xFFFF8A70),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}
