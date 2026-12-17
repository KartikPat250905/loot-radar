package com.radarlabs.freegameradar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.radarlabs.freegameradar.data.model.PlatformStat
import com.radarlabs.freegameradar.data.models.ClaimedGame
import com.radarlabs.freegameradar.data.models.GameDto
import com.radarlabs.freegameradar.data.repository.GameRepository
import com.radarlabs.freegameradar.data.repository.UserStatsRepository
import com.radarlabs.freegameradar.util.Logger
import kotlin.math.round
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FilteredStats(
    val count: Int,
    val totalWorth: Double,
)

class UserStatsViewModel(
    private val userStatsRepository: UserStatsRepository,
    private val gameRepository: GameRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(GameTypeFilter.ALL)
    val filter: StateFlow<GameTypeFilter> = _filter

    private var gameDetailViewCount = 0

    private val _showGameDetailAd = Channel<Unit>(Channel.BUFFERED)
    val showGameDetailAd = _showGameDetailAd.receiveAsFlow()

    val claimedValue: StateFlow<Float> = userStatsRepository.getClaimedValue()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = 0f
        )

    val claimedGameIds: StateFlow<List<Long>> = userStatsRepository.getClaimedGameIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val claimedGamesWithTimestamps: StateFlow<Map<Long, Long>> = userStatsRepository.getClaimedGamesWithTimestamps()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap()
        )

    val claimedGameSnapshots: StateFlow<List<ClaimedGame>> = userStatsRepository.getClaimedGameSnapshots()
        .map { snapshots ->
            snapshots.distinctBy { it.id }
                .sortedWith(
                    compareBy<ClaimedGame> { it.claimedAtMillis == 0L }
                        .thenByDescending { it.claimedAtMillis }
                )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val earlierClaimsCount: StateFlow<Int> = combine(claimedGameIds, claimedGameSnapshots) { ids, snapshots ->
        val snapshotIds = snapshots.map { it.id }.toSet()
        ids.count { it !in snapshotIds }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = 0
    )

    val earlierClaimsValue: StateFlow<Double> = combine(claimedValue, claimedGameSnapshots) { totalValue, snapshots ->
        val snapshotSum = snapshots.sumOf { it.worth }
        val diff = totalValue.toDouble() - snapshotSum
        val rounded = round(diff * 100.0) / 100.0
        maxOf(0.0, rounded)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = 0.0
    )

    private val _cachedGameIds = MutableStateFlow<Set<Long>>(emptySet())
    val cachedGameIds: StateFlow<Set<Long>> = _cachedGameIds.asStateFlow()

    init {
        refreshCachedGameIds()
        viewModelScope.launch {
            claimedGameSnapshots.collect {
                refreshCachedGameIds()
            }
        }
        viewModelScope.launch {
            try {
                userStatsRepository.backfillMissingSnapshots()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Logger.e("UserStatsViewModel", "Error in backfillMissingSnapshots on startup: ", e)
            }
        }
        viewModelScope.launch {
            userStatsRepository.getClaimedValue().collect { value ->
                Logger.d("UserStatsViewModel", "Claimed value updated: $value")
            }
        }
    }

    val filteredStats: StateFlow<FilteredStats> = combine(gameRepository.getFreeGames(), filter) { allGames, filter ->
        val filteredGames = when (filter) {
            GameTypeFilter.ALL -> allGames
            GameTypeFilter.GAMES -> allGames.filter { it.type?.lowercase() == "game" }
            GameTypeFilter.DLC -> allGames.filter { it.type?.lowercase() == "dlc" }
            GameTypeFilter.EARLY_ACCESS -> allGames.filter { it.type?.lowercase() == "early access" }
        }.distinctBy { it.id }

        var totalWorth = 0.0

        filteredGames.forEach { game ->
            val worth = parsePriceToDouble(game.worth)
            totalWorth += worth
        }

        FilteredStats(
            count = filteredGames.size,
            totalWorth = totalWorth,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FilteredStats(0, 0.0)
    )

    val platformStats: StateFlow<List<PlatformStat>> = gameRepository.getFreeGames()
        .map { allGames ->
            val baseGames = allGames
                .filter { game -> game.type?.lowercase() != "dlc" }
                .distinctBy { it.id }

            val platformCounts = mutableMapOf<String, MutableList<Double>>()

            baseGames.forEach { game ->
                val worth = parsePriceToDouble(game.worth)

                val mainPlatform = extractMainPlatform(game.platforms ?: "Unknown")
                platformCounts.getOrPut(mainPlatform) { mutableListOf() }.add(worth)
            }

            platformCounts.map { (platform, worths) ->
                PlatformStat(
                    platform = platform,
                    count = worths.size,
                    totalWorth = worths.sum()
                )
            }.sortedByDescending { it.count }

        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private fun extractMainPlatform(platformString: String): String {
        val lower = platformString.lowercase()

        return when {
            lower.contains("epic games store") || lower.contains("epic-games-store") -> "Epic Games"
            lower.contains("steam") -> "Steam"
            lower.contains("gog") -> "GOG"
            lower.contains("itch.io") || lower.contains("itchio") -> "Itch.io"
            lower.contains("ubisoft") -> "Ubisoft"
            lower.contains("origin") -> "EA Origin"
            lower.contains("battlenet") || lower.contains("battle.net") -> "Battle.net"

            lower.contains("ps5") || lower.contains("ps4") -> "PlayStation"
            lower.contains("xbox") -> "Xbox"
            lower.contains("switch") -> "Nintendo Switch"

            lower.contains("drm-free") || lower.contains("drm free") -> "DRM-Free"

            else -> "Other"
        }
    }

    private fun parsePriceToDouble(priceString: String?): Double {
        if (priceString.isNullOrBlank()) return 0.0

        return priceString
            .replace("$", "")
            .replace("N/A", "0")
            .replace("Free", "0")
            .trim()
            .toDoubleOrNull()
            ?.coerceAtLeast(0.0)
            ?: 0.0
    }

    private fun parsePriceToFloat(priceString: String?): Float {
        if (priceString.isNullOrBlank()) return 0f

        return priceString
            .replace("$", "")
            .replace("N/A", "0")
            .replace("Free", "0")
            .trim()
            .toFloatOrNull()
            ?.coerceAtLeast(0f)
            ?: 0f
    }

    fun onGameDetailView() {
        gameDetailViewCount++
        if (gameDetailViewCount % 6 == 0) {
            viewModelScope.launch {
                _showGameDetailAd.send(Unit)
            }
        }
    }

    fun updateFilter(filter: GameTypeFilter) {
        _filter.value = filter
    }

    fun syncClaimedValue() {
        viewModelScope.launch {
            Logger.d("UserStatsViewModel", "Syncing claimed value...")
            userStatsRepository.syncClaimedValue()
        }
    }

    fun addToClaimedValue(gameId: Long, worthString: String?) {
        viewModelScope.launch {
            try {
                val validWorth = parsePriceToFloat(worthString)
                userStatsRepository.addToClaimedValue(gameId, validWorth)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Logger.e("UserStatsViewModel", "Error adding to claimed value: ", e)
            }
        }
    }

    fun recordClaimedGame(game: GameDto) {
        viewModelScope.launch {
            try {
                userStatsRepository.recordClaimedGame(game)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Logger.e("UserStatsViewModel", "Error recording claimed game snapshot: ", e)
            }
        }
    }

    fun backfillMissingSnapshots() {
        viewModelScope.launch {
            try {
                userStatsRepository.backfillMissingSnapshots()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Logger.e("UserStatsViewModel", "Error backfilling missing snapshots: ", e)
            }
        }
    }

    fun resetStats() {
        userStatsRepository.resetStats()
    }

    fun refreshCachedGameIds() {
        viewModelScope.launch {
            try {
                _cachedGameIds.value = gameRepository.getCachedGameIds()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Logger.e("UserStatsViewModel", "Error refreshing cached game IDs: ", e)
            }
        }
    }
}
