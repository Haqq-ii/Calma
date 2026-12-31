package com.fantasticefive.calma.core.cache

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.fantasticefive.calma.DemoSuite
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@DemoSuite
class PublicCatalogTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val directory = File(context.cacheDir, "catalog-fixture-" + UUID.randomUUID())
    private val databases = mutableListOf<CatalogDatabase>()
    private val item = CatalogMetadata("fixture", 1, "Materi sintetis", ContentKind.ARTICLE)
    private var now = 1_000L

    @Before fun prepare() { check(directory.mkdir()) }

    @After fun cleanup() {
        databases.forEach { it.close() }
        directory.deleteRecursively()
    }

    private fun open(env: String, clock: () -> Long = { now }): PublicCatalogRepository {
        val db = CatalogDatabase.open(context, directory, env)
        databases.add(db)
        return PublicCatalogRepository(db.metadata(), clock)
    }

    @Test fun failedSnapshotRollsBackAndRetryReplacesIt() = runBlocking {
        val catalog = open("demo")
        val original = CatalogEntry(item, true, true, true)
        catalog.connectionChanged(true) { listOf(original) }
        val sqlite = databases.single().openHelper.writableDatabase
        sqlite.execSQL("""CREATE TRIGGER reject_fixture BEFORE INSERT ON public_metadata
            WHEN NEW.code = 'blocked' BEGIN SELECT RAISE(ABORT, 'fixture'); END""")
        val replacement = listOf("fresh", "blocked").map { original.copy(metadata = item.copy(code = it)) }
        catalog.refresh { replacement }
        val fallback = catalog.state().first()
        assertEquals(CatalogDisplay.CACHED, fallback.display)
        assertEquals(listOf(item), fallback.items)
        sqlite.execSQL("DROP TRIGGER reject_fixture")
        catalog.refresh { replacement }
        assertEquals(listOf("blocked", "fresh"), catalog.observe().first().map { it.code })
    }

    @Test fun crudAndReopen() = runBlocking {
        val first = open("demo")
        first.update(item, true, true, true)
        assertEquals(listOf(item), first.observe().first())
        val revised = item.copy(version = 2, title = "Edisi dua")
        first.update(revised, true, true, true)
        databases.removeAt(0).close()
        val second = open("demo")
        assertEquals(listOf(revised), second.observe().first())
        second.invalidate(item.code)
        assertTrue(second.observe().first().isEmpty())
    }

    @Test fun defaultExpiryAndEnvironmentIsolation() = runBlocking {
        val demo = open("demo")
        demo.update(item, true, true, true)
        for (env in listOf("test", "dev")) assertTrue(open(env).observe().first().isEmpty())
        now += PublicCatalogRepository.MAX_TTL_MILLIS - 1
        assertEquals(listOf(item), demo.observe().first())
        now++
        assertTrue(demo.observe().first().isEmpty())
    }

    @Test fun activeObserverExpiresWithoutWrite() = runBlocking {
        val demo = open("demo", System::currentTimeMillis)
        demo.update(item, true, true, true, ttlMillis = 2_000)
        val events = withTimeout(10_000) { demo.observe().take(2).toList() }
        assertEquals(listOf(listOf(item), emptyList<CatalogMetadata>()), events)
    }

    @Test fun revokedEligibilityAndBulkInvalidation() = runBlocking {
        val demo = open("demo")
        for (flags in listOf(Triple(false,true,true), Triple(true,false,true), Triple(true,true,false))) {
            demo.update(item, true, true, true)
            demo.update(item, flags.first, flags.second, flags.third)
            assertTrue(demo.observe().first().isEmpty())
        }
        demo.update(item, true, true, true)
        demo.invalidateAll()
        assertTrue(demo.observe().first().isEmpty())
    }
}
