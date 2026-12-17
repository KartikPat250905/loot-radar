package com.radarlabs.freegameradar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.radarlabs.freegameradar.core.createSettings
import com.radarlabs.freegameradar.data.DatabaseDriverFactory
import com.radarlabs.freegameradar.data.remote.ApiService
import com.radarlabs.freegameradar.data.repository.GameRepository
import com.radarlabs.freegameradar.data.repository.NotificationRepository
import com.radarlabs.freegameradar.data.repository.UserStatsRepository
import com.radarlabs.freegameradar.db.GameDatabase
import com.radarlabs.freegameradar.review.ReviewSettingsRepository
import com.radarlabs.freegameradar.review.ReviewSettingsRepositoryImpl

@Composable
fun AppContainer(
    userStatsRepository: UserStatsRepository,
    content: @Composable (
        gameRepository: GameRepository,
        notificationRepository: NotificationRepository,
        userStatsRepository: UserStatsRepository,
        reviewSettingsRepository: ReviewSettingsRepository
    ) -> Unit
) {
    // Create a single instance of the database and repository for the UI
    val driver = remember { DatabaseDriverFactory.createDriver() }
    val database = remember { GameDatabase(driver) }
    val apiService = remember { ApiService() }
    val gameRepository = remember { GameRepository(apiService) }
    val notificationRepository = remember { NotificationRepository(database) }
    val settings = remember { createSettings() } // Use the new factory
    val reviewSettingsRepository = remember { ReviewSettingsRepositoryImpl(settings) }

    content(gameRepository, notificationRepository, userStatsRepository, reviewSettingsRepository)
}
