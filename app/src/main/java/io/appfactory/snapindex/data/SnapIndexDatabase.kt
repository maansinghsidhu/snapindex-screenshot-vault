package io.appfactory.snapindex.data

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.domain.SmartEntity
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "screenshots", indices = [Index(value = ["key"], unique = true)])
data class ScreenshotEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val key: String,
    val uri: String?,
    val name: String,
    val takenAt: Long,
    val indexedAt: Long,
    val ocrText: String,
    val bucket: String,
    val entities: String,
    val tags: String,
    val embedding: String,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    @ColumnInfo(defaultValue = "0") val archivedAt: Long = 0,
    val vaulted: Boolean = false,
    val isDemo: Boolean = false,
) {
    val bucketEnum: ScreenshotBucket get() = ScreenshotBucket.fromName(bucket)
    val smartEntities: List<SmartEntity> get() = SmartEntity.decode(entities)
}

@Fts4(contentEntity = ScreenshotEntity::class)
@Entity(tableName = "screenshots_fts")
data class ScreenshotFts(val ocrText: String, val name: String, val tags: String)

@Dao
// Room DAO consolidates single-table screenshot queries and flag mutations for atomic FTS sync.
@Suppress("TooManyFunctions")
interface ScreenshotDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: ScreenshotEntity): Long

    @Query("SELECT * FROM screenshots WHERE archived = 0 AND vaulted = 0 ORDER BY pinned DESC, takenAt DESC")
    fun observeActive(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE archived = 1 AND vaulted = 0 ORDER BY archivedAt DESC")
    fun observeArchived(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE vaulted = 1 ORDER BY takenAt DESC")
    fun observeVaulted(): Flow<List<ScreenshotEntity>>

    @Query(
        "SELECT s.* FROM screenshots s JOIN screenshots_fts f ON s.rowId = f.rowid " +
            "WHERE screenshots_fts MATCH :match AND s.archived = 0 AND s.vaulted = 0 " +
            "ORDER BY s.pinned DESC, s.takenAt DESC",
    )
    suspend fun search(match: String): List<ScreenshotEntity>

    @Query("SELECT * FROM screenshots WHERE archived = 0 AND vaulted = 0")
    suspend fun activeSnapshot(): List<ScreenshotEntity>

    @Query("SELECT * FROM screenshots")
    suspend fun allSnapshot(): List<ScreenshotEntity>

    @Query("SELECT * FROM screenshots WHERE pinned = 1 LIMIT 1")
    suspend fun pinnedOrNull(): ScreenshotEntity?

    @Query("SELECT * FROM screenshots WHERE key = :key LIMIT 1")
    suspend fun byKey(key: String): ScreenshotEntity?

    @Query("SELECT key FROM screenshots")
    suspend fun allKeys(): List<String>

    @Query("UPDATE screenshots SET archived = :archived, archivedAt = :at, pinned = 0 WHERE key = :key")
    suspend fun setArchived(key: String, archived: Boolean, at: Long)

    @Query("UPDATE screenshots SET pinned = 0")
    suspend fun clearPins()

    @Query("UPDATE screenshots SET pinned = :pinned WHERE key = :key")
    suspend fun setPinned(key: String, pinned: Boolean)

    @Query(
        "UPDATE screenshots SET vaulted = :vaulted, pinned = 0, " +
            "archived = CASE WHEN :vaulted THEN 0 ELSE archived END WHERE key = :key",
    )
    suspend fun setVaulted(key: String, vaulted: Boolean)

    @Query("DELETE FROM screenshots WHERE key = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM screenshots WHERE isDemo = 1")
    suspend fun deleteDemo()

    @Query("DELETE FROM screenshots WHERE archived = 1 AND vaulted = 0")
    suspend fun deleteArchived()
}

@Database(entities = [ScreenshotEntity::class, ScreenshotFts::class], version = 1, exportSchema = true)
abstract class SnapIndexDatabase : RoomDatabase() {
    abstract fun screenshotDao(): ScreenshotDao

    @Volatile
    private var fts5Supported: Boolean? = null

    private fun isFts5Supported(db: SupportSQLiteDatabase): Boolean =
        fts5Supported ?: hasFts5CompileOption(db).also { fts5Supported = it }

    fun upsertFts5(entity: ScreenshotEntity) {
        runCatching {
            val db = openHelper.writableDatabase
            if (!isFts5Supported(db)) return
            ensureFts5Table(db)
            db.execSQL("DELETE FROM screenshots_fts5 WHERE shot_key = ?", arrayOf(entity.key))
            db.compileStatement(
                "INSERT INTO screenshots_fts5 (shot_key, name, ocr_text, tags, bucket) VALUES (?, ?, ?, ?, ?)",
            ).use { stmt ->
                stmt.bindString(1, entity.key)
                stmt.bindString(2, entity.name)
                stmt.bindString(3, entity.ocrText)
                stmt.bindString(4, entity.tags)
                stmt.bindString(5, entity.bucket)
                stmt.executeInsert()
            }
        }
    }

    fun deleteFts5Key(key: String) {
        runCatching {
            val db = openHelper.writableDatabase
            if (!isFts5Supported(db)) return
            ensureFts5Table(db)
            db.execSQL("DELETE FROM screenshots_fts5 WHERE shot_key = ?", arrayOf(key))
        }
    }

    fun rebuildFts5(entities: List<ScreenshotEntity>) {
        runCatching {
            val db = openHelper.writableDatabase
            if (!isFts5Supported(db)) return
            ensureFts5Table(db)
            db.beginTransaction()
            try {
                db.execSQL("DELETE FROM screenshots_fts5")
                db.compileStatement(
                    "INSERT INTO screenshots_fts5 (shot_key, name, ocr_text, tags, bucket) VALUES (?, ?, ?, ?, ?)",
                ).use { stmt ->
                    entities.forEach { e ->
                        stmt.clearBindings()
                        stmt.bindString(1, e.key)
                        stmt.bindString(2, e.name)
                        stmt.bindString(3, e.ocrText)
                        stmt.bindString(4, e.tags)
                        stmt.bindString(5, e.bucket)
                        stmt.executeInsert()
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    /** Queries FTS5 with BM25 ranking; returns null if FTS5 is unavailable on this SQLite build. */
    fun queryFts5(matchExpr: String, limit: Int = DEFAULT_LIMIT): List<ScreenshotEntity>? {
        val db = openHelper.readableDatabase
        return if (isFts5Supported(db)) executeFts5Query(db, matchExpr, limit) else null
    }

    private fun executeFts5Query(db: SupportSQLiteDatabase, matchExpr: String, limit: Int): List<ScreenshotEntity>? =
        try {
            val keys = mutableListOf<String>()
            db.query(
                """
                    SELECT s.key FROM screenshots s
                    JOIN screenshots_fts5 f ON s.key = f.shot_key
                    WHERE screenshots_fts5 MATCH ? AND s.archived = 0 AND s.vaulted = 0
                    ORDER BY s.pinned DESC, bm25(screenshots_fts5, 0.0, 2.0, 1.5, 1.0, 0.8), s.takenAt DESC
                    LIMIT ?
                """.trimIndent(),
                arrayOf(matchExpr, limit),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    keys += cursor.getString(0)
                }
            }
            if (keys.isEmpty()) emptyList() else loadOrderedByKeys(db, keys)
        } catch (_: SQLiteException) {
            null
        }

    private fun loadOrderedByKeys(db: SupportSQLiteDatabase, keys: List<String>): List<ScreenshotEntity> {
        val placeholders = keys.joinToString(",") { "?" }
        val byKey = mutableMapOf<String, ScreenshotEntity>()
        db.query(
            "SELECT * FROM screenshots WHERE key IN ($placeholders)",
            keys.toTypedArray(),
        ).use { c ->
            val rowIdCol = c.getColumnIndexOrThrow("rowId")
            val keyCol = c.getColumnIndexOrThrow("key")
            val uriCol = c.getColumnIndexOrThrow("uri")
            val nameCol = c.getColumnIndexOrThrow("name")
            val takenCol = c.getColumnIndexOrThrow("takenAt")
            val indexedCol = c.getColumnIndexOrThrow("indexedAt")
            val ocrCol = c.getColumnIndexOrThrow("ocrText")
            val bucketCol = c.getColumnIndexOrThrow("bucket")
            val entitiesCol = c.getColumnIndexOrThrow("entities")
            val tagsCol = c.getColumnIndexOrThrow("tags")
            val embedCol = c.getColumnIndexOrThrow("embedding")
            val pinnedCol = c.getColumnIndexOrThrow("pinned")
            val archivedCol = c.getColumnIndexOrThrow("archived")
            val archivedAtCol = c.getColumnIndexOrThrow("archivedAt")
            val vaultedCol = c.getColumnIndexOrThrow("vaulted")
            val demoCol = c.getColumnIndexOrThrow("isDemo")
            while (c.moveToNext()) {
                val e =
                    ScreenshotEntity(
                        rowId = c.getLong(rowIdCol),
                        key = c.getString(keyCol),
                        uri = if (c.isNull(uriCol)) null else c.getString(uriCol),
                        name = c.getString(nameCol),
                        takenAt = c.getLong(takenCol),
                        indexedAt = c.getLong(indexedCol),
                        ocrText = c.getString(ocrCol),
                        bucket = c.getString(bucketCol),
                        entities = c.getString(entitiesCol),
                        tags = c.getString(tagsCol),
                        embedding = c.getString(embedCol),
                        pinned = c.getInt(pinnedCol) != 0,
                        archived = c.getInt(archivedCol) != 0,
                        archivedAt = c.getLong(archivedAtCol),
                        vaulted = c.getInt(vaultedCol) != 0,
                        isDemo = c.getInt(demoCol) != 0,
                    )
                byKey[e.key] = e
            }
        }
        return keys.mapNotNull { byKey[it] }
    }

    companion object {
        private const val DEFAULT_LIMIT = 200

        fun build(context: Context): SnapIndexDatabase = Room
            .databaseBuilder(context.applicationContext, SnapIndexDatabase::class.java, "snapindex.db")
            .addCallback(
                object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        runCatching {
                            if (hasFts5CompileOption(db)) ensureFts5Table(db)
                        }
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        runCatching {
                            if (hasFts5CompileOption(db)) {
                                ensureFts5Table(db)
                                reconcileFts5IfNeeded(db)
                            }
                        }
                    }
                },
            ).build()

        internal fun hasFts5CompileOption(db: SupportSQLiteDatabase): Boolean = runCatching {
            db.query("PRAGMA compile_options").use { c ->
                while (c.moveToNext()) {
                    if (c.getString(0).equals("ENABLE_FTS5", ignoreCase = true)) return@runCatching true
                }
                false
            }
        }.getOrDefault(false)

        internal fun ensureFts5Table(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS screenshots_fts5 USING fts5(
                    shot_key UNINDEXED,
                    name,
                    ocr_text,
                    tags,
                    bucket,
                    tokenize = 'unicode61'
                )
                """.trimIndent(),
            )
        }

        internal fun reconcileFts5IfNeeded(db: SupportSQLiteDatabase) {
            var mainCount = 0L
            var ftsCount = 0L
            db.query("SELECT (SELECT COUNT(*) FROM screenshots), (SELECT COUNT(*) FROM screenshots_fts5)").use { c ->
                if (c.moveToFirst()) {
                    mainCount = c.getLong(0)
                    ftsCount = c.getLong(1)
                }
            }
            if (mainCount != ftsCount) {
                db.beginTransaction()
                try {
                    db.execSQL("DELETE FROM screenshots_fts5")
                    db.execSQL(
                        "INSERT INTO screenshots_fts5 (shot_key, name, ocr_text, tags, bucket) " +
                            "SELECT key, name, ocrText, tags, bucket FROM screenshots",
                    )
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
    }
}
