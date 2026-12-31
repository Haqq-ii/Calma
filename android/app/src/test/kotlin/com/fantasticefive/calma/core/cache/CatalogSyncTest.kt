package com.fantasticefive.calma.core.cache

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test

class CatalogSyncTest {
    private class FixtureDao : MetadataDao {
        val rows = MutableStateFlow(emptyList<MetadataRow>())
        override fun observe() = rows
        override suspend fun save(row: MetadataRow) { rows.value = rows.value.filterNot { it.code == row.code } + row }
        override suspend fun invalidate(code: String) { rows.value = rows.value.filterNot { it.code == code } }
        override suspend fun clear() { rows.value = emptyList() }
        override suspend fun replaceSnapshot(rows: List<MetadataRow>) { this.rows.value = rows }
    }
    private val entry = CatalogEntry(CatalogMetadata("demo", 1, "Materi", ContentKind.ARTICLE), true, true, true)
    private var now = 1000L
    private val repository = PublicCatalogRepository(FixtureDao()) { now }
    private suspend fun display() = repository.state().first().display

    @Test fun recoveryFallbackExpiryAndRetry() = runBlocking {
        var calls = 0
        val good = PublicCatalogSource { calls++; listOf(entry) }
        val fail = PublicCatalogSource { throw java.io.IOException() }
        assertEquals(CatalogDisplay.OFFLINE, display())
        repository.connectionChanged(true, good)
        repository.connectionChanged(true, good)
        assertEquals(1, calls)
        assertEquals(CatalogDisplay.ONLINE, display())
        repository.connectionChanged(false, good)
        assertEquals(CatalogDisplay.CACHED, display())
        repository.connectionChanged(true, fail)
        assertEquals(CatalogDisplay.CACHED, display())
        now += PublicCatalogRepository.MAX_TTL_MILLIS
        assertEquals(CatalogDisplay.EXPIRED, display())
        assertTrue(repository.state().first().items.isEmpty())
        repository.refresh(good)
        assertEquals(CatalogDisplay.ONLINE, display())
        repository.refresh { listOf(entry.copy(rightsConfirmed = false)) }
        assertEquals(CatalogDisplay.EMPTY, display())
        repository.refresh(fail)
        assertEquals(CatalogDisplay.ERROR, display())
    }

    @Test fun staleResponseCannotUndoRevocation() = runBlocking {
        val pending = CompletableDeferred<List<CatalogEntry>>()
        val first = launch(start = CoroutineStart.UNDISPATCHED) { repository.connectionChanged(true) { pending.await() } }
        assertEquals(CatalogDisplay.LOADING, display())
        repository.refresh { error("duplicate") }
        repository.connectionChanged(false) { emptyList() }
        repository.connectionChanged(true) { emptyList() }
        pending.complete(listOf(entry))
        first.join()
        assertEquals(CatalogDisplay.EMPTY, display())
    }
}
