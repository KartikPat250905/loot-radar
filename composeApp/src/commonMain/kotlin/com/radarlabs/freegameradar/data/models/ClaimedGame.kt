package com.radarlabs.freegameradar.data.models

import kotlinx.serialization.Serializable

@Serializable
data class ClaimedGame(
    val id: Long,
    val title: String,
    val imageUrl: String,
    val worth: Double,
    val claimedAtMillis: Long
)
