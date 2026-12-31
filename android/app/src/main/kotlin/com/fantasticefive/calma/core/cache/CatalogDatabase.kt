package com.fantasticefive.calma.core.cache

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import com.fantasticefive.calma.BuildConfig
import java.io.File
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "public_metadata")
internal data class MetadataRow(
    @PrimaryKey val code: String,
    val version: Int,
    val title: String,
    val kind: ContentKind,
    val checkedAt: Long,
    val expiresAt: Long,
)

@Dao
internal interface MetadataDao {
    @Query("SELECT * FROM public_metadata ORDER BY code")
    fun observe(): Flow<List<MetadataRow>>

    @androidx.room.Transaction
    suspend fun replaceSnapshot(rows: List<MetadataRow>) {
        clear()
        rows.forEach { save(it) }
    }

    @Upsert
    suspend fun save(row: MetadataRow)

    @Query("DELETE FROM public_metadata WHERE code = :code")
    suspend fun invalidate(code: String)

    @Query("DELETE FROM public_metadata")
    suspend fun clear()
}

@Database(entities = [MetadataRow::class], version = 1, exportSchema = true)
internal abstract class CatalogDatabase : RoomDatabase() {
    abstract fun metadata(): MetadataDao

    companion object {
        fun open(context: Context, directory: File, environment: String): CatalogDatabase {
            require(environment in setOf("demo", "test", "dev"))
            val file = File(directory, "public-catalog-$environment.db")
            return Room.databaseBuilder(context.applicationContext, CatalogDatabase::class.java, file.absolutePath)
                .build()
        }
    }
}

object PublicCatalogProvider {
    private var repository: PublicCatalogRepository? = null

    @Synchronized
    fun get(context: Context): PublicCatalogRepository {
        return repository ?: CatalogDatabase.open(context, context.noBackupFilesDir, BuildConfig.CALMA_MODE)
            .let { PublicCatalogRepository(it.metadata()) }
            .also { repository = it }
    }
}
