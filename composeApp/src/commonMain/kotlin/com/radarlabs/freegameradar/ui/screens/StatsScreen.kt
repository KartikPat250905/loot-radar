package com.radarlabs.freegameradar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.radarlabs.freegameradar.data.models.ClaimedGame
import com.radarlabs.freegameradar.ui.components.ClaimStatsCards
import com.radarlabs.freegameradar.ui.components.TotalClaimedBar
import com.radarlabs.freegameradar.ui.navigation.Screen
import com.radarlabs.freegameradar.ui.viewmodel.UserStatsViewModel
import com.radarlabs.freegameradar.util.formatWorth
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun StatsScreen(
    viewModel: UserStatsViewModel,
    modifier: Modifier = Modifier,
    navController: NavController? = null
) {
    LaunchedEffect(Unit) {
        viewModel.refreshCachedGameIds()
    }

    val claimedValue by viewModel.claimedValue.collectAsState()
    val claimedGamesWithTimestamps by viewModel.claimedGamesWithTimestamps.collectAsState()
    val claimedGameSnapshots by viewModel.claimedGameSnapshots.collectAsState()
    val earlierClaimsCount by viewModel.earlierClaimsCount.collectAsState()
    val earlierClaimsValue by viewModel.earlierClaimsValue.collectAsState()
    val cachedGameIds by viewModel.cachedGameIds.collectAsState()

    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D1B2A),
                        Color(0xFF1B263B),
                        Color(0xFF0D1B2A)
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "Your Game Statistics",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFE5E7EB),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        TotalClaimedBar(claimedValue = claimedValue)

        Spacer(modifier = Modifier.height(24.dp))

        // Your Loot Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Loot",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFE5E7EB)
                )
                if (claimedGameSnapshots.isNotEmpty()) {
                    Text(
                        text = "${claimedGameSnapshots.size}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF9CA3AF)
                    )
                }
            }

            if (claimedGameSnapshots.isEmpty() && earlierClaimsCount == 0) {
                // Empty state
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B263B)),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Text(
                        text = "Games you claim will show up here.",
                        fontSize = 14.sp,
                        color = Color(0xFF9CA3AF),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val visibleSnapshots = if (isExpanded) claimedGameSnapshots else claimedGameSnapshots.take(5)

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    visibleSnapshots.forEach { snapshot ->
                        key(snapshot.id) {
                            val isAvailableInFeed = snapshot.id in cachedGameIds
                            LootRowCard(
                                snapshot = snapshot,
                                isAvailableInFeed = isAvailableInFeed,
                                onClick = {
                                    if (isAvailableInFeed && navController != null) {
                                        navController.navigate(Screen.Details.createRoute(snapshot.id))
                                    }
                                }
                            )
                        }
                    }

                    if (claimedGameSnapshots.size > 5) {
                        TextButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = if (isExpanded) "Show less" else "Show all (${claimedGameSnapshots.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        }
                    }

                    if (earlierClaimsCount > 0) {
                        EarlierClaimsCard(
                            count = earlierClaimsCount,
                            value = earlierClaimsValue
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        ClaimStatsCards(
            claimedGamesWithTimestamps = claimedGamesWithTimestamps,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun LootRowCard(
    snapshot: ClaimedGame,
    isAvailableInFeed: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isAvailableInFeed) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B263B)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (snapshot.imageUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                ) {
                    AsyncImage(
                        model = snapshot.imageUrl,
                        contentDescription = snapshot.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .weight(1f)
            ) {
                Text(
                    text = snapshot.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFE5E7EB),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = formatWorth(snapshot.worth),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF10B981)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = formatClaimedDate(snapshot.claimedAtMillis),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF9CA3AF)
                )
            }
        }
    }
}

@Composable
private fun EarlierClaimsCard(
    count: Int,
    value: Double
) {
    val text = if (value > 0.0) {
        "Earlier claims ($count) • ${formatWorth(value)}"
    } else {
        "Earlier claims ($count)"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B263B)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF9CA3AF),
            modifier = Modifier.padding(14.dp)
        )
    }
}

private fun formatClaimedDate(claimedAtMillis: Long): String {
    if (claimedAtMillis == 0L) return "Claimed earlier"

    return try {
        val instant = Instant.fromEpochMilliseconds(claimedAtMillis)
        val timeZone = TimeZone.currentSystemDefault()
        val date = instant.toLocalDateTime(timeZone)
        val currentYear = Clock.System.now().toLocalDateTime(timeZone).year

        val monthStr = when (date.monthNumber) {
            1 -> "Jan"
            2 -> "Feb"
            3 -> "Mar"
            4 -> "Apr"
            5 -> "May"
            6 -> "Jun"
            7 -> "Jul"
            8 -> "Aug"
            9 -> "Sep"
            10 -> "Oct"
            11 -> "Nov"
            12 -> "Dec"
            else -> "Jan"
        }

        if (date.year == currentYear) {
            "Claimed $monthStr ${date.dayOfMonth}"
        } else {
            "Claimed $monthStr ${date.dayOfMonth}, ${date.year}"
        }
    } catch (_: Exception) {
        "Claimed earlier"
    }
}
