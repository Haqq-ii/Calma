package com.fantasticefive.calma.core.cache

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.fantasticefive.calma.core.designsystem.CalmaButton

/** Return one complete authoritative snapshot for the active environment, never a single page. */
fun interface PublicCatalogSource {
    suspend fun fetch(): List<CatalogEntry>
}

data class CatalogEntry(val metadata: CatalogMetadata, val isPublic: Boolean, val released: Boolean, val rightsConfirmed: Boolean)
enum class CatalogDisplay { LOADING, ONLINE, OFFLINE, CACHED, EMPTY, EXPIRED, ERROR }
data class CatalogState(val display: CatalogDisplay, val items: List<CatalogMetadata>, val canRefresh: Boolean)

@Composable
fun CatalogStatus(state: CatalogState, retry: () -> Unit) {
    Column {
        Text(when (state.display) {
            CatalogDisplay.LOADING -> "Memperbarui katalog…"
            CatalogDisplay.ONLINE -> "Katalog terkini"
            CatalogDisplay.OFFLINE -> "Katalog belum tersedia secara offline"
            CatalogDisplay.CACHED -> "Menampilkan katalog tersimpan"
            CatalogDisplay.EMPTY -> "Belum ada konten publik"
            CatalogDisplay.EXPIRED -> "Katalog tersimpan sudah kedaluwarsa"
            CatalogDisplay.ERROR -> "Katalog belum dapat diperbarui"
        })
        if (state.canRefresh && state.display in setOf(CatalogDisplay.CACHED, CatalogDisplay.EXPIRED, CatalogDisplay.ERROR)) {
            CalmaButton("Coba lagi", retry)
        }
    }
}
