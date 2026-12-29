package com.radarlabs.freegameradar.data.repository

import com.radarlabs.freegameradar.data.auth.AuthRepository
import com.radarlabs.freegameradar.data.models.ClaimedGame
import com.radarlabs.freegameradar.data.models.GameDto
import com.radarlabs.freegameradar.data.models.User
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.SettingsListener
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeAuthRepository : AuthRepository {
    override suspend fun login(email: String, password: String): Result<User> = Result.failure(Exception())
    override suspend fun register(email: String, password: String): Result<User> = Result.failure(Exception())
    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)
    override suspend fun continueAsGuest(): Result<User> = Result.failure(Exception())
    override suspend fun signInAsGuest(): Result<User> = Result.failure(Exception())
    override fun getAuthStateFlow(): Flow<User?> = flowOf(null)
    override fun isUserLoggedIn(): Boolean = false
    override suspend fun signOut() {}
    override suspend fun deleteAccount(): Result<Unit> = Result.success(Unit)
    override suspend fun linkAccount(email: String, password: String): Result<User> = Result.failure(Exception())
    override suspend fun isAdFree(): Boolean = false
}

class FakeObservableSettings : ObservableSettings {
    private val map = mutableMapOf<String, Any>()
    private val listeners = mutableMapOf<String, MutableList<() -> Unit>>()

    private fun notifyListeners(key: String) {
        listeners[key]?.toList()?.forEach { it.invoke() }
    }

    override val keys: Set<String> get() = map.keys
    override val size: Int get() = map.size

    override fun clear() { map.clear() }
    override fun remove(key: String) { map.remove(key); notifyListeners(key) }
    override fun hasKey(key: String): Boolean = map.containsKey(key)

    override fun putInt(key: String, value: Int) { map[key] = value; notifyListeners(key) }
    override fun getInt(key: String, defaultValue: Int): Int = map[key] as? Int ?: defaultValue
    override fun getIntOrNull(key: String): Int? = map[key] as? Int

    override fun putLong(key: String, value: Long) { map[key] = value; notifyListeners(key) }
    override fun getLong(key: String, defaultValue: Long): Long = map[key] as? Long ?: defaultValue
    override fun getLongOrNull(key: String): Long? = map[key] as? Long

    override fun putString(key: String, value: String) { map[key] = value; notifyListeners(key) }
    override fun getString(key: String, defaultValue: String): String = map[key] as? String ?: defaultValue
    override fun getStringOrNull(key: String): String? = map[key] as? String

    override fun putFloat(key: String, value: Float) { map[key] = value; notifyListeners(key) }
    override fun getFloat(key: String, defaultValue: Float): Float = map[key] as? Float ?: defaultValue
    override fun getFloatOrNull(key: String): Float? = map[key] as? Float

    override fun putDouble(key: String, value: Double) { map[key] = value; notifyListeners(key) }
    override fun getDouble(key: String, defaultValue: Double): Double = map[key] as? Double ?: defaultValue
    override fun getDoubleOrNull(key: String): Double? = map[key] as? Double

    override fun putBoolean(key: String, value: Boolean) { map[key] = value; notifyListeners(key) }
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = map[key] as? Boolean ?: defaultValue
    override fun getBooleanOrNull(key: String): Boolean? = map[key] as? Boolean

    override fun addIntListener(key: String, defaultValue: Int, callback: (Int) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        list.add { callback(getInt(key, defaultValue)) }
        return object : SettingsListener { override fun deactivate() { list.remove { callback(getInt(key, defaultValue)) } } }
    }
    override fun addLongListener(key: String, defaultValue: Long, callback: (Long) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        list.add { callback(getLong(key, defaultValue)) }
        return object : SettingsListener { override fun deactivate() {} }
    }
    override fun addStringListener(key: String, defaultValue: String, callback: (String) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getString(key, defaultValue)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addFloatListener(key: String, defaultValue: Float, callback: (Float) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getFloat(key, defaultValue)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addDoubleListener(key: String, defaultValue: Double, callback: (Double) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getDouble(key, defaultValue)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addBooleanListener(key: String, defaultValue: Boolean, callback: (Boolean) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getBoolean(key, defaultValue)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addIntOrNullListener(key: String, callback: (Int?) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getIntOrNull(key)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addLongOrNullListener(key: String, callback: (Long?) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getLongOrNull(key)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addStringOrNullListener(key: String, callback: (String?) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getStringOrNull(key)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addFloatOrNullListener(key: String, callback: (Float?) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getFloatOrNull(key)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addDoubleOrNullListener(key: String, callback: (Double?) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getDoubleOrNull(key)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
    override fun addBooleanOrNullListener(key: String, callback: (Boolean?) -> Unit): SettingsListener {
        val list = listeners.getOrPut(key) { mutableListOf() }
        val cb = { callback(getBooleanOrNull(key)) }
        list.add(cb)
        return object : SettingsListener { override fun deactivate() { list.remove(cb) } }
    }
}

class ClaimedGameTest {

    private fun createRepository(settings: FakeObservableSettings = FakeObservableSettings()): UserStatsRepository {
        return UserStatsRepository(FakeAuthRepository(), settings)
    }

    @Test
    fun testDedupeSnapshotList() {
        val snapshots = listOf(
            ClaimedGame(1L, "Game A", "thumbA", 10.0, 1000L),
            ClaimedGame(1L, "Game A Duplicate", "thumbA2", 10.0, 1000L),
            ClaimedGame(2L, "Game B", "thumbB", 20.0, 2000L)
        )
        val deduped = snapshots.distinctBy { it.id }
        assertEquals(2, deduped.size)
        assertEquals(1L, deduped[0].id)
        assertEquals(2L, deduped[1].id)
    }

    @Test
    fun testOrderingWithZeroTimestampLast() {
        val snapshots = listOf(
            ClaimedGame(1L, "Game A", "", 10.0, 1000L),
            ClaimedGame(2L, "Game B (Unknown Date)", "", 15.0, 0L),
            ClaimedGame(3L, "Game C", "", 20.0, 5000L),
            ClaimedGame(4L, "Game D", "", 5.0, 2000L),
            ClaimedGame(5L, "Game E (Unknown Date)", "", 8.0, 0L)
        )

        val sorted = snapshots.distinctBy { it.id }
            .sortedWith(
                compareBy<ClaimedGame> { it.claimedAtMillis == 0L }
                    .thenByDescending { it.claimedAtMillis }
            )

        val expectedIds = listOf(3L, 4L, 1L, 2L, 5L)
        assertEquals(expectedIds, sorted.map { it.id })
    }

    @Test
    fun testBackfillMatchedVsUnmatched() = runBlocking {
        val settings = FakeObservableSettings()
        val repo = createRepository(settings)

        val timestampsJson = """{"101": 1000, "102": 2000}"""
        settings.putString("claimed_games_with_timestamps", timestampsJson)

        val cachedGames = listOf(
            GameDto(id = 101L, title = "Cached Game 101", worth = "$15.00", thumbnail = "img101")
        )

        repo.backfillMissingSnapshots(cachedGamesSupplier = { cachedGames })

        val snapshots = repo.getClaimedGameSnapshots().first()
        assertEquals(1, snapshots.size)
        assertEquals(101L, snapshots[0].id)
        assertEquals("Cached Game 101", snapshots[0].title)
        assertEquals(15.0, snapshots[0].worth)
        assertEquals(1000L, snapshots[0].claimedAtMillis)
    }

    @Test
    fun testBackfillIsIdempotent() = runBlocking {
        val settings = FakeObservableSettings()
        val repo = createRepository(settings)

        val timestampsJson = """{"101": 1000, "102": 2000}"""
        settings.putString("claimed_games_with_timestamps", timestampsJson)

        val cachedGames = listOf(
            GameDto(id = 101L, title = "Game 101", worth = "$10.00"),
            GameDto(id = 102L, title = "Game 102", worth = "$20.00")
        )

        repo.backfillMissingSnapshots(cachedGamesSupplier = { cachedGames })
        val firstRunSnapshots = repo.getClaimedGameSnapshots().first()

        repo.backfillMissingSnapshots(cachedGamesSupplier = { cachedGames })
        val secondRunSnapshots = repo.getClaimedGameSnapshots().first()

        assertEquals(2, firstRunSnapshots.size)
        assertEquals(firstRunSnapshots, secondRunSnapshots)
    }

    @Test
    fun testEarlierClaimsValueNeverNegative() {
        val claimedValue = 10.0
        val snapshotWorthSum = 15.0
        val diff = claimedValue - snapshotWorthSum
        val rounded = round(diff * 100.0) / 100.0
        val result = maxOf(0.0, rounded)

        assertEquals(0.0, result)
    }

    @Test
    fun testRemoteOnlyIdAppearsAsEarlierClaimUntilCached() = runBlocking {
        val settings = FakeObservableSettings()
        val repo = createRepository(settings)

        val timestampsJson = """{"301": 0}"""
        settings.putString("claimed_games_with_timestamps", timestampsJson)
        settings.putFloat("claimed_value", 25f)

        repo.backfillMissingSnapshots(cachedGamesSupplier = { emptyList() })

        var claimedIds = repo.getClaimedGameIds().first()
        var snapshots = repo.getClaimedGameSnapshots().first()
        var snapshotIds = snapshots.map { it.id }.toSet()
        var earlierClaimsCount = claimedIds.count { it !in snapshotIds }

        assertEquals(1, earlierClaimsCount)
        assertEquals(0, snapshots.size)

        val cachedGames = listOf(
            GameDto(id = 301L, title = "Remote Game 301", worth = "$25.00")
        )
        repo.backfillMissingSnapshots(cachedGamesSupplier = { cachedGames })

        claimedIds = repo.getClaimedGameIds().first()
        snapshots = repo.getClaimedGameSnapshots().first()
        snapshotIds = snapshots.map { it.id }.toSet()
        earlierClaimsCount = claimedIds.count { it !in snapshotIds }

        assertEquals(0, earlierClaimsCount)
        assertEquals(1, snapshots.size)
        assertEquals(301L, snapshots[0].id)
        assertEquals(0L, snapshots[0].claimedAtMillis)
    }

    @Test
    fun testAddToClaimedValueEmitsLocalUpdatesImmediately() = runBlocking {
        val settings = FakeObservableSettings()
        val repo = createRepository(settings)

        assertEquals(0f, repo.getClaimedValue().first())
        assertEquals(emptyList<Long>(), repo.getClaimedGameIds().first())

        repo.addToClaimedValue(gameId = 42L, worth = 19.99f)

        assertEquals(19.99f, repo.getClaimedValue().first())
        assertEquals(listOf(42L), repo.getClaimedGameIds().first())
    }

    @Test
    fun testCorruptJsonInSnapshotKeyIsNotOverwrittenByRecordClaimedGame() = runBlocking {
        val settings = FakeObservableSettings()
        val repo = createRepository(settings)

        val corruptJson = "{ invalid json content }"
        settings.putString("claimed_games_snapshot", corruptJson)

        val game = GameDto(id = 101L, title = "Game 101", worth = "$10.00")
        repo.recordClaimedGame(game)

        assertEquals(corruptJson, settings.getString("claimed_games_snapshot", ""))
    }
}
