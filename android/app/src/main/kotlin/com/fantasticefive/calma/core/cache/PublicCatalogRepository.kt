package com.fantasticefive.calma.core.cache

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest

enum class ContentKind { ARTICLE, VIDEO, MUSIC, READING, EXERCISE }

data class CatalogMetadata(val code: String, val version: Int, val title: String, val kind: ContentKind) {
    init {
        require(code.isNotBlank() && title.isNotBlank() && version > 0)
    }
}

/** Metadata only. Supply eligibility from the authoritative public catalog response. */
class PublicCatalogRepository internal constructor(
    private val dao: MetadataDao,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    companion object {
        const val MAX_TTL_MILLIS = 24 * 60 * 60 * 1000L
    }

    private val lock = Mutex()
    private var generation = 0L
    private enum class Link { OFFLINE, IDLE, LOADING, READY, FAILED }
    private val link = MutableStateFlow(Link.OFFLINE)

    /** Notify only validated connectivity. Repeated callbacks share the current request. */
    suspend fun connectionChanged(online: Boolean, source: PublicCatalogSource) {
        val ticket = lock.withLock {
            if (!online) {
                generation++
                link.value = Link.OFFLINE
                return
            }
            if (link.value != Link.OFFLINE) return
            link.value = Link.LOADING
            ++generation
        }
        fetch(ticket, source)
    }

    suspend fun refresh(source: PublicCatalogSource) {
        val ticket = lock.withLock {
            if (link.value == Link.OFFLINE || link.value == Link.LOADING) return
            link.value = Link.LOADING
            ++generation
        }
        fetch(ticket, source)
    }

    private suspend fun fetch(ticket: Long, source: PublicCatalogSource) {
        try {
            val snapshot = source.fetch().toList()
            require(snapshot.distinctBy { it.metadata.code }.size == snapshot.size)
            lock.withLock {
                if (ticket != generation) return
                val now = nowMillis()
                dao.replaceSnapshot(snapshot.filter { it.isPublic && it.released && it.rightsConfirmed }.map {
                    val item = it.metadata
                    MetadataRow(item.code, item.version, item.title, item.kind, now, Math.addExact(now, MAX_TTL_MILLIS))
                })
                link.value = Link.READY
            }
        } catch (e: CancellationException) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                lock.withLock { if (ticket == generation) link.value = Link.IDLE }
            }
            throw e
        } catch (e: Exception) {
            lock.withLock { if (ticket == generation) link.value = Link.FAILED }
        }
    }

    private fun supersedeRequest() {
        generation++
        if (link.value == Link.LOADING) link.value = Link.IDLE
    }

    suspend fun update(
        metadata: CatalogMetadata,
        isPublic: Boolean,
        isReleased: Boolean,
        rightsConfirmed: Boolean,
        ttlMillis: Long = MAX_TTL_MILLIS,
    ) {
        if (!isPublic || !isReleased || !rightsConfirmed) {
            invalidate(metadata.code)
            return
        }
        require(ttlMillis in 1..MAX_TTL_MILLIS)
        val checkedAt = nowMillis()
        lock.withLock {
            supersedeRequest()
            dao.save(MetadataRow(metadata.code, metadata.version, metadata.title, metadata.kind,
            checkedAt, Math.addExact(checkedAt, ttlMillis)))
        }
    }

    /** Emit expiry even when no other write invalidates the Room query. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun cached() = dao.observe().transformLatest { rows ->
        var remaining = rows
        while (true) {
            val now = nowMillis()
            remaining = remaining.filter { now >= it.checkedAt && now < it.expiresAt }
            emit(remaining.map { CatalogMetadata(it.code, it.version, it.title, it.kind) } to (rows.isNotEmpty() && remaining.isEmpty()))
            val nextExpiry = remaining.minOfOrNull { it.expiresAt } ?: break
            delay((nextExpiry - nowMillis()).coerceAtLeast(1))
        }
    }.distinctUntilChanged()

    fun observe(): Flow<List<CatalogMetadata>> = cached().map { it.first }

    fun state(): Flow<CatalogState> = combine(cached(), link) { (items, expired), status ->
        val display = when {
            expired -> CatalogDisplay.EXPIRED
            status == Link.LOADING -> CatalogDisplay.LOADING
            items.isNotEmpty() && status != Link.READY -> CatalogDisplay.CACHED
            status == Link.OFFLINE -> CatalogDisplay.OFFLINE
            status == Link.FAILED || status == Link.IDLE -> CatalogDisplay.ERROR
            items.isEmpty() -> CatalogDisplay.EMPTY
            else -> CatalogDisplay.ONLINE
        }
        CatalogState(display, items, status != Link.OFFLINE && status != Link.LOADING)
    }

    suspend fun invalidate(code: String) = lock.withLock {
        supersedeRequest()
        dao.invalidate(code)
    }

    suspend fun invalidateAll() = lock.withLock {
        supersedeRequest()
        dao.clear()
    }
}
