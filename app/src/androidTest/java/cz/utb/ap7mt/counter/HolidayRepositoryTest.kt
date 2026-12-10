package cz.utb.ap7mt.counter

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import cz.utb.ap7mt.counter.data.local.*
import cz.utb.ap7mt.counter.data.remote.*
import cz.utb.ap7mt.counter.data.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.UUID

class HolidayRepositoryTest {
    private val today = LocalDate.parse("2026-10-15")
    private class FakeApi : HolidayApi {
        var fail = false
        var response = listOf(HolidayDto("id", "2026-10-28", listOf(HolidayNameDto("CS", "Svátek"))))
        override suspend fun holidays(from: String, to: String, country: String, language: String): List<HolidayDto> {
            if (fail) throw java.io.IOException("offline")
            return response
        }
    }

    @Test fun cacheSurvivesRestartFailureAndRemovesStaleRows() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "test-${UUID.randomUUID()}.db"
        val preferencesFile = File(context.cacheDir, "$name.preferences_pb")
        val storeJob = SupervisorJob()
        val preferences = HolidayPreferences(
            PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + storeJob)) { preferencesFile }
        )
        var database = Room.databaseBuilder(context, HolidayDatabase::class.java, name).build()
        val api = FakeApi()
        try {
            var repository = DefaultHolidayRepository(api, database.holidays(), preferences)
            assertNull(repository.observeHolidays().first())
            assertNull(repository.observeSelectedHolidayId().first())
            api.fail = true
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertNull(repository.observeHolidays().first())
            api.fail = false
            repository.refresh(today); repository.refresh(today)
            assertEquals(1, repository.observeHolidays().first()!!.holidays.size)
            repository.selectHoliday("id")
            database.close()
            database = Room.databaseBuilder(context, HolidayDatabase::class.java, name).build()
            repository = DefaultHolidayRepository(api, database.holidays(), preferences)
            api.fail = true
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertEquals("id", repository.observeHolidays().first()!!.holidays.single().id)
            assertEquals("id", repository.observeSelectedHolidayId().first())
            api.fail = false
            api.response = listOf(HolidayDto("id", "invalid", emptyList()))
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertEquals("id", repository.observeHolidays().first()!!.holidays.single().id)
            api.response = emptyList()
            repository.refresh(today)
            val empty = repository.observeHolidays().first()!!
            assertTrue(empty.holidays.isEmpty())
            assertTrue(empty.covers(today))
            assertFalse(empty.covers(LocalDate.parse("2027-01-01")))
        } finally {
            database.close()
            context.deleteDatabase(name)
            storeJob.cancelAndJoin()
            preferencesFile.delete()
        }
    }

    @Test fun failedInsertRollsBackDeletion() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, HolidayDatabase::class.java).build()
        try {
            val dao = database.holidays()
            val metadata = CacheMetadata(validFrom = "2026-10-15", validTo = "2027-12-31", updatedAt = 42)
            val original = HolidayEntity("original", "Původní", "2026-10-28")
            dao.replaceCache(listOf(original), metadata)
            val duplicate = HolidayEntity("same", "Nový", "2026-11-17")
            assertTrue(runCatching { dao.replaceCache(listOf(duplicate, duplicate), metadata.copy(updatedAt = 99)) }.isFailure)
            val retained = dao.observeCache().first()!!
            assertEquals(listOf(original), retained.holidays)
            assertEquals(42L, retained.metadata.updatedAt)
        } finally { database.close() }
    }
}
